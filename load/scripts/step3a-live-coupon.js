// STEP 3-A. LIVE 쿠폰 발급 동시성 (실행 금지: 사용자 별도 승인 전까지 실행하지 않는다)
//
// 실제 호출 경로 (develop·main 코드 확인):
//   클라이언트 → live-service  POST /api/v1/lives/{liveId}/coupon-claims   body: {"couponIds":[...]} (최대 5개)
//   live-service → coupon-service  POST /internal/v1/shop-coupons/{shopCouponId}/claims  (CouponIssueClientImpl)
//   coupon-service 처리: UserCouponIssueFacade.issue
//     1) Redis 쇼핑몰 쿠폰 락 lock:shop-coupon:claim:{shopCouponUuid} (SET NX, LEASE 5초, 대기 15초, 재시도 20ms)
//     2) 트랜잭션: shop_coupon 행 PESSIMISTIC_WRITE 잠금 (lockForIssue) → 기존 발급(requestId) 확인
//        → 발급 가능 검증 → issued_quantity 증가 → user_coupon 저장
//     3) 트랜잭션 커밋 후 락 해제
//   사용자 중복 방지: user_coupon.issue_request_id UNIQUE 제약 + 사용자별 제한 검사
//
// 주의: 문서 지침의 "LIVE = DB 비관적 락만" 가정과 달리, 현재 코드는 LIVE 발급도 Redis 쇼핑몰 쿠폰 락을 먼저 잡는다.
//       결과 해석 시 이 구조를 반영한다.
//
// 테스트 설계: shared-iterations로 요청 수를 정확히 REQUEST_COUNT건으로 고정한다.
//   - 사용자 분산 (SAME_USER=0): 요청마다 다른 토큰 → 재고 경합 측정
//   - 동일 사용자 (SAME_USER=1): 한 토큰으로만 요청 → 중복 발급 방지 측정
// 선행 조건: 방송 RUNNING, 쿠폰이 시청자 조건으로 잠금 해제된 상태여야 발급 가능 (미해제 시 실패로 기록됨)

import http from 'k6/http';
import exec from 'k6/execution';
import { Counter, Trend } from 'k6/metrics';
import { SharedArray } from 'k6/data';

const BASE = __ENV.BASE_URL || 'http://8.230.5.198:8080';
const LIVE_ID = __ENV.LIVE_ID;
const COUPON_ID = __ENV.COUPON_ID; // shop_coupon_uuid
const VUS = parseInt(__ENV.VUS || '5', 10);
const REQUEST_COUNT = parseInt(__ENV.REQUEST_COUNT || '5', 10);
const MAX_DURATION = __ENV.MAX_DURATION || '5m';
const SAME_USER = __ENV.SAME_USER === '1';
// 단계마다 다른 사용자 집합을 쓰도록 토큰 시작 위치를 옮긴다 (1인 1개 제한 때문에 이전 단계와 겹치면 결과가 왜곡된다)
const TOKEN_OFFSET = parseInt(__ENV.TOKEN_OFFSET || '0', 10);
const TOKEN_FILE = __ENV.TOKEN_FILE || '../tokens/tokens10k.csv';

const tokens = new SharedArray('tokens', () =>
  open(TOKEN_FILE)
    .split('\n')
    .filter((l) => l.trim().length > 0)
    .map((l) => l.split(',')[1]),
);

const issued = new Counter('live_coupon_issued');             // 결과 ISSUED
const alreadyIssued = new Counter('live_coupon_already');     // 결과 ALREADY_ISSUED
const otherResult = new Counter('live_coupon_other_result');  // 그 밖의 결과 값 (본문 기록)
const httpFailed = new Counter('live_coupon_http_failed');    // 상태 코드별 (status 태그)
const networkFailed = new Counter('live_coupon_network_failed'); // 응답 없음 (error_code 태그)
const claimLatency = new Trend('live_coupon_claim_ms', true);

export const options = {
  scenarios: {
    live_coupon_claim: {
      executor: 'shared-iterations',
      vus: VUS,
      iterations: REQUEST_COUNT,
      maxDuration: MAX_DURATION,
    },
  },
  // 임계값 판정은 데이터 정합성 검증(재고·발급 이력)과 함께 본다. k6 지표만으로 PASS 판정하지 않는다.
  thresholds: {
    live_coupon_claim_ms: ['p(95)<500', 'p(99)<1000'],
  },
  summaryTrendStats: ['avg', 'min', 'med', 'p(90)', 'p(95)', 'p(99)', 'max'],
};

export default function () {
  if (!LIVE_ID || !COUPON_ID) {
    throw new Error('LIVE_ID, COUPON_ID 환경변수가 필요하다');
  }
  const i = exec.scenario.iterationInTest;
  const token = SAME_USER ? tokens[0] : tokens[(TOKEN_OFFSET + i) % tokens.length];

  const res = http.post(
    `${BASE}/api/v1/lives/${LIVE_ID}/coupon-claims`,
    JSON.stringify({ couponIds: [COUPON_ID] }),
    {
      headers: {
        Authorization: `Bearer ${token}`,
        'Content-Type': 'application/json',
      },
      tags: { name: 'live_coupon_claim' },
    },
  );
  claimLatency.add(res.timings.duration);

  if (res.status === 0) {
    networkFailed.add(1, { error_code: String(res.error_code || 'unknown') });
    return;
  }
  if (res.status !== 200) {
    // 응답 본문의 코드(예: COUPON4091 재고 소진, COUPON4092 락 대기 초과)를 함께 기록한다
    const errBody = res.json();
    const code = (errBody && errBody.code) || 'NO_CODE';
    httpFailed.add(1, { status: String(res.status), code: String(code) });
    return;
  }
  const body = res.json();
  const results = (body && body.data && body.data.results) || [];
  const mine = results.find((r) => r.couponId === COUPON_ID) || results[0];
  const result = mine ? mine.result : 'NO_RESULT';
  if (result === 'ISSUED') issued.add(1);
  else if (result === 'ALREADY_ISSUED') alreadyIssued.add(1);
  else otherResult.add(1, { result: String(result) });
}
