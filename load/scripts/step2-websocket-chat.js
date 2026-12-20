// STEP 2. WebSocket + STOMP 채팅 (실행 금지: 사용자 별도 승인 전까지 실행하지 않는다)
//
// 실제 구현 (live-service, develop 기준 코드 확인):
//   연결      : ws://{게이트웨이}/ws  (STOMP over WebSocket, SockJS 없음, 서브프로토콜 기본값)
//               LiveHandshakeInterceptor: 게이트웨이가 넣은 X-Account-Id 없으면 401로 거절
//               X-User-Role(SELLER/MANAGER/그 외)으로 발신자 역할 결정
//   구독      : /topic/lives/{liveUuid}           (시청자, 권한 검사 없음)
//               /topic/lives/{liveUuid}/seller    (판매자, LiveSubscriptionInterceptor가 쓰기 권한 검사)
//   발송      : /app/lives/{liveUuid}/chat-messages
//               본문 DTO: { "content": string(1~100자, @NotBlank @Size(max=100)), "pinned": boolean }
//               pinned는 SELLER 역할일 때만 적용
//   처리      : 방송이 RUNNING/PAUSED이고 chatEnabled=true여야 함 (아니면 예외)
//               1) Redis Stream live:chat:messages에 XADD (버퍼)
//               2) Redis Pub/Sub 채널 /topic/lives/{liveUuid}에 publish, 본문은 {type,live_id,seq,occurred_at,payload}
//               3) 모든 인스턴스가 /topic/lives/* 패턴을 구독해 자기 연결 클라이언트에게 전달
//               4) 배치(LiveChatMessageBatchSaver, live.chat.batch.enabled)가 Stream → MongoDB live_chat_messages 저장
//
// 테스트 식별자: DTO에 필드를 추가할 수 없으므로 content 안에 'k6|runId|vu|seq|sentAtMs' 형식으로 넣는다.
//
// 측정 방식: 발행과 수신을 같은 k6 VM의 시계(Date.now)로 비교하므로 시계 오차가 없다.
// 기대 수신 수: 메시지 하나당 발행 시점에 연결 중인 구독자 수 (구독 완료 후 발행한 것만 집계).

import ws from 'k6/ws';
import { check, sleep } from 'k6';
import { Counter, Trend } from 'k6/metrics';
import { SharedArray } from 'k6/data';

const WS_URL = __ENV.WS_URL || 'ws://8.230.5.198:8080/ws';
const LIVE_ID = __ENV.LIVE_ID;
const VUS = parseInt(__ENV.VUS || '5', 10);
const DURATION = __ENV.DURATION || '2m';
const PUBLISHERS = parseInt(__ENV.PUBLISHERS || '1', 10);          // 메시지를 보내는 VU 수 (VU 1..PUBLISHERS)
const MESSAGES_PER_PUBLISHER = parseInt(__ENV.MESSAGES_PER_PUBLISHER || '10', 10);
const MESSAGE_INTERVAL_MS = parseInt(__ENV.MESSAGE_INTERVAL_MS || '5000', 10);
const RUN_ID = __ENV.RUN_ID || `run-${Date.now()}`;
const TOKEN_FILE = __ENV.TOKEN_FILE || '../tokens/tokens.csv';

const tokens = new SharedArray('tokens', () =>
  open(TOKEN_FILE)
    .split('\n')
    .filter((l) => l.trim().length > 0)
    .map((l) => {
      const [accountId, token] = l.split(',');
      return { accountId, token };
    }),
);

const stompConnected = new Counter('step2_stomp_connected');
const stompFailed = new Counter('step2_stomp_connect_failed');
const subscribed = new Counter('step2_subscribed');
const messagesSent = new Counter('step2_messages_sent');
const messagesReceived = new Counter('step2_messages_received');          // 이 테스트 식별자와 일치하는 수신
const messagesDuplicate = new Counter('step2_messages_duplicate');
const messagesOtherRun = new Counter('step2_messages_other');             // 다른 사용자·다른 실행의 메시지
const stompErrors = new Counter('step2_stomp_error_frames');
const deliveryLatency = new Trend('step2_delivery_latency_ms', true);

export const options = {
  scenarios: {
    step2_chat: {
      executor: 'constant-vus',
      vus: VUS,
      duration: DURATION,
    },
  },
  // 임계값은 계획 문서 기준의 초기 목표. 최종 판정은 사용자 확인 후.
  thresholds: {
    step2_stomp_connect_failed: ['count==0'],
    step2_stomp_error_frames: ['count==0'],
    step2_delivery_latency_ms: ['p(95)<500', 'p(99)<1000'],
  },
  summaryTrendStats: ['avg', 'min', 'med', 'p(90)', 'p(95)', 'p(99)', 'max'],
};

const NUL = '\u0000';

function frame(command, headers, body) {
  const lines = Object.entries(headers).map(([k, v]) => `${k}:${v}`);
  return `${command}\n${lines.join('\n')}\n\n${body || ''}${NUL}`;
}

function parseFrame(raw) {
  const sep = raw.indexOf('\n\n');
  const head = sep === -1 ? raw : raw.slice(0, sep);
  const body = sep === -1 ? '' : raw.slice(sep + 2).replace(/\u0000$/, '');
  const lines = head.split('\n');
  return { command: lines[0], body };
}

function markerOf(content) {
  // k6|runId|vu|seq|sentAtMs
  const parts = (content || '').split('|');
  if (parts.length !== 5 || parts[0] !== 'k6') return null;
  return { runId: parts[1], vu: parts[2], seq: parts[3], sentAt: parseInt(parts[4], 10) };
}

export default function () {
  if (!LIVE_ID) {
    throw new Error('LIVE_ID 환경변수가 필요하다');
  }
  const vu = __VU;
  const user = tokens[(vu - 1) % tokens.length];
  const isPublisher = vu <= PUBLISHERS;
  const seenMarkers = new Set();
  // 프런트엔드(src/service/live/chat/liveChatSocket.ts)와 같은 방식: 토큰은 Sec-WebSocket-Protocol로 보낸다.
  //   new WebSocket(url, ["v12.stomp", token])
  // 게이트웨이 WS_ALLOWED_ORIGINS(https://livepick.site 등)에 있는 Origin이 없으면 403으로 거절된다.
  const params = {
    headers: {
      Origin: __ENV.WS_ORIGIN || 'https://livepick.site',
      'Sec-WebSocket-Protocol': `v12.stomp, ${user.token}`,
    },
  };

  let subscribedAt = 0;
  let sentCount = 0;

  const res = ws.connect(WS_URL, params, function (socket) {
    socket.on('open', () => {
      socket.send(frame('CONNECT', { 'accept-version': '1.2', 'heart-beat': '0,0' }));
    });

    socket.on('message', (data) => {
      const f = parseFrame(data);
      if (f.command === 'CONNECTED') {
        stompConnected.add(1);
        socket.send(frame('SUBSCRIBE', { id: `sub-${vu}`, destination: `/topic/lives/${LIVE_ID}` }));
        return;
      }
      if (f.command === 'ERROR') {
        stompErrors.add(1);
        return;
      }
      if (f.command === 'MESSAGE') {
        let env;
        try {
          env = JSON.parse(f.body);
        } catch (e) {
          return;
        }
        const payload = env && env.payload ? env.payload : {};
        const marker = markerOf(payload.content);
        if (!marker || marker.runId !== RUN_ID) {
          messagesOtherRun.add(1);
          return;
        }
        const key = `${marker.vu}|${marker.seq}`;
        if (seenMarkers.has(key)) {
          messagesDuplicate.add(1);
          return;
        }
        seenMarkers.add(key);
        messagesReceived.add(1);
        deliveryLatency.add(Date.now() - marker.sentAt);
      }
    });

    socket.on('error', () => {
      stompFailed.add(1);
    });

    // 구독 완료 후 잠깐 기다렸다가 발행 시작 (구독 전 메시지는 기대 수신에서 제외)
    socket.setTimeout(() => {
      subscribed.add(1);
      subscribedAt = Date.now();
    }, 1000);

    if (isPublisher) {
      for (let i = 1; i <= MESSAGES_PER_PUBLISHER; i++) {
        socket.setTimeout(() => {
          const sentAt = Date.now();
          const content = `k6|${RUN_ID}|${vu}|${i}|${sentAt}`;
          const body = JSON.stringify({ content, pinned: false });
          socket.send(frame('SEND', {
            destination: `/app/lives/${LIVE_ID}/chat-messages`,
            'content-type': 'application/json',
            'content-length': String(body.length),
          }, body));
          sentCount += 1;
          messagesSent.add(1);
        }, 2000 + i * MESSAGE_INTERVAL_MS);
      }
    }

    // 실행 시간 안에서 연결 유지 후 정상 종료
    socket.setTimeout(() => {
      socket.send(frame('DISCONNECT', { receipt: `bye-${vu}` }));
      socket.close();
    }, parseDurationMs(DURATION) - 2000);
  });

  check(res, { 'ws upgrade 101': (r) => r && r.status === 101 });
  if (!res || res.status !== 101) {
    stompFailed.add(1);
    // 실패 직후 바로 다음 반복으로 넘어가면 재연결 폭주가 된다. 실패 시 쉬고 끝낸다.
    sleep(5);
    return;
  }
  sleep(0.1);
}

function parseDurationMs(d) {
  const m = /^(\d+)(s|m)$/.exec(d);
  if (!m) return 120000;
  return parseInt(m[1], 10) * (m[2] === 'm' ? 60000 : 1000);
}
