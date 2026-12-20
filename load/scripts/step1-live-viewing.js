// STEP 1. LIVE 시청 전체 흐름 (목록 → 상세 → 입장 → HLS playlist/segment → heartbeat → 접속자 수 → 퇴장)
//
// 실제 API (Controller 확인):
//   GET    /api/v1/lives?page=&size=                         (인증 불필요, 목록)
//   GET    /api/v1/lives/{liveId}                            (인증 필요, Bearer)
//   POST   /api/v1/lives/{liveId}/viewer-sessions            (인증 필요, 헤더 X-Device-Id 필수)
//   PUT    /api/v1/lives/{liveId}/viewer-sessions/me/heartbeat
//   GET    /api/v1/lives/{liveId}/viewer-sessions/count      (접속자 수)
//   DELETE /api/v1/lives/{liveId}/viewer-sessions/me         (퇴장)
// HLS: {HLS_BASE}/{liveId}.m3u8 (nginx-rtmp, location /hls → /tmp/hls/)
//
// Redis 세션 구조 (ViewerSessionRepositoryImpl 확인):
//   live:viewers:{liveUuid}              ZSET, member=userId+deviceId, score=마지막 heartbeat(ms)
//   live:viewer:session:{liveUuid}:{m}   세션 키
//   live:viewer:current:{m}              현재 시청 중인 방송
//   live:visitors:{liveUuid}             SET, 방문자 수
// 만료: HEARTBEAT_TIMEOUT_MILLIS = 60,000 ms (LiveViewerSessionServiceImpl), 정리 스케줄러 10초 주기
//
// 실패 기록: 요청마다 결과를 step1_request_error 카운터에 남긴다.
//   kind=network  : 연결·타임아웃 등 HTTP 응답이 없는 경우 (error_code 태그)
//   kind=http     : 응답은 왔으나 4xx/5xx (status 태그)
// 주의: 승인된 VUS 단계에서만 실행한다.

import http from 'k6/http';
import { check, sleep } from 'k6';
import { Counter, Rate, Trend } from 'k6/metrics';
import { SharedArray } from 'k6/data';

const BASE = __ENV.BASE_URL || 'http://8.230.5.198:8080';
const HLS_BASE = __ENV.HLS_BASE_URL || 'http://8.230.5.198:8088/hls';
const LIVE_ID = __ENV.LIVE_ID;
const VUS = parseInt(__ENV.VUS || '5', 10);
const DURATION = __ENV.DURATION || '2m';
const HEARTBEAT_INTERVAL_SEC = parseInt(__ENV.HEARTBEAT_INTERVAL_SEC || '20', 10); // 60초 만료 기준의 1/3
const CYCLES = parseInt(__ENV.CYCLES || '3', 10);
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

// 요청 종류별 성공률
const listRate = new Rate('step1_live_list_ok');
const detailRate = new Rate('step1_live_detail_ok');
const enterRate = new Rate('step1_viewer_enter_ok');
const playlistRate = new Rate('step1_hls_playlist_ok');
const segmentRate = new Rate('step1_hls_segment_ok');
const heartbeatRate = new Rate('step1_heartbeat_ok');
const countRate = new Rate('step1_viewer_count_ok');
const leaveRate = new Rate('step1_viewer_leave_ok');
const segmentsMissing = new Counter('step1_hls_no_segment_in_playlist');
const segmentBytes = new Trend('step1_hls_segment_bytes');
const viewerCountSeen = new Trend('step1_viewer_count_value');
// 요청별 실패 원인 (kind, name, status 또는 error_code 태그)
const requestError = new Counter('step1_request_error');

export const options = {
  scenarios: {
    step1_live_viewing: {
      executor: 'constant-vus',
      vus: VUS,
      duration: DURATION,
    },
  },
  // 임계값은 노션 계획 문서(섹션 6)의 초기 목표값을 그대로 사용한다. 최종 합격 판정은 사용자 확인 후.
  thresholds: {
    http_req_failed: ['rate<0.01'],
    'http_req_duration{name:live_list}': ['p(95)<500', 'p(99)<1000'],
    'http_req_duration{name:live_detail}': ['p(95)<500', 'p(99)<1000'],
    'http_req_duration{name:viewer_enter}': ['p(95)<500', 'p(99)<1000'],
    'http_req_duration{name:viewer_heartbeat}': ['p(95)<500', 'p(99)<1000'],
    'http_req_duration{name:viewer_count}': ['p(95)<500', 'p(99)<1000'],
    'http_req_duration{name:viewer_leave}': ['p(95)<500', 'p(99)<1000'],
  },
  summaryTrendStats: ['avg', 'min', 'med', 'p(90)', 'p(95)', 'p(99)', 'max'],
};

function auth(user, device) {
  return {
    Authorization: `Bearer ${user.token}`,
    'X-Device-Id': device,
    'Content-Type': 'application/json',
  };
}

// 응답이 없으면(네트워크·타임아웃) error_code, 응답이 왔으면 4xx/5xx 상태 코드로 기록한다.
function trackFailure(res, name) {
  if (res.status === 0) {
    requestError.add(1, { kind: 'network', name, error_code: String(res.error_code || 'unknown') });
  } else if (res.status >= 400) {
    requestError.add(1, { kind: 'http', name, status: String(res.status) });
  }
}

function parseSegments(playlistBody) {
  return playlistBody
    .split('\n')
    .map((l) => l.trim())
    .filter((l) => l.length > 0 && !l.startsWith('#'));
}

export default function () {
  if (!LIVE_ID) {
    throw new Error('LIVE_ID 환경변수가 필요하다');
  }
  const vu = __VU;
  const user = tokens[(vu - 1) % tokens.length];
  const device = `k6-step1-${vu}`;

  // 1. 목록 조회 (인증 불필요)
  const list = http.get(`${BASE}/api/v1/lives?page=0&size=5`, { tags: { name: 'live_list' } });
  listRate.add(list.status === 200);
  trackFailure(list, 'live_list');
  check(list, { 'list 200': (r) => r.status === 200 });

  // 2. 상세 조회
  const detail = http.get(`${BASE}/api/v1/lives/${LIVE_ID}`, {
    headers: auth(user, device),
    tags: { name: 'live_detail' },
  });
  detailRate.add(detail.status === 200);
  trackFailure(detail, 'live_detail');
  check(detail, { 'detail 200': (r) => r.status === 200 });

  // 3. 입장
  const enter = http.post(`${BASE}/api/v1/lives/${LIVE_ID}/viewer-sessions`, '{}', {
    headers: auth(user, device),
    tags: { name: 'viewer_enter' },
  });
  enterRate.add(enter.status === 200);
  trackFailure(enter, 'viewer_enter');
  check(enter, { 'enter 200': (r) => r.status === 200 });

  for (let c = 0; c < CYCLES; c++) {
    sleep(HEARTBEAT_INTERVAL_SEC);

    // 4. Heartbeat
    const hb = http.put(`${BASE}/api/v1/lives/${LIVE_ID}/viewer-sessions/me/heartbeat`, null, {
      headers: auth(user, device),
      tags: { name: 'viewer_heartbeat' },
    });
    heartbeatRate.add(hb.status === 200);
    trackFailure(hb, 'viewer_heartbeat');

    // 5. HLS playlist (m3u8)
    const pl = http.get(`${HLS_BASE}/${LIVE_ID}.m3u8`, { tags: { name: 'hls_playlist' } });
    playlistRate.add(pl.status === 200);
    trackFailure(pl, 'hls_playlist');

    // 6. HLS segment (playlist의 마지막 세그먼트)
    if (pl.status === 200) {
      const segs = parseSegments(pl.body);
      if (segs.length === 0) {
        segmentsMissing.add(1);
        segmentRate.add(false);
      } else {
        const last = segs[segs.length - 1];
        const segUrl = last.startsWith('http') ? last : `${HLS_BASE}/${last}`;
        const seg = http.get(segUrl, { tags: { name: 'hls_segment' } });
        segmentRate.add(seg.status === 200);
        segmentBytes.add(seg.body ? seg.body.length : 0);
        trackFailure(seg, 'hls_segment');
      }
    } else {
      segmentRate.add(false);
    }

    // 7. 접속자 수 조회
    const cnt = http.get(`${BASE}/api/v1/lives/${LIVE_ID}/viewer-sessions/count`, {
      headers: auth(user, device),
      tags: { name: 'viewer_count' },
    });
    countRate.add(cnt.status === 200);
    trackFailure(cnt, 'viewer_count');
    if (cnt.status === 200) {
      const v = cnt.json('data.viewerCount');
      if (typeof v === 'number') viewerCountSeen.add(v);
    }
  }

  // 8. 퇴장
  const leave = http.del(`${BASE}/api/v1/lives/${LIVE_ID}/viewer-sessions/me`, null, {
    headers: auth(user, device),
    tags: { name: 'viewer_leave' },
  });
  leaveRate.add(leave.status === 204 || leave.status === 200);
  trackFailure(leave, 'viewer_leave');
}
