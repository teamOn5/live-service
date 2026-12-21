// STEP 3-B. 일반 쿠폰 발급 동시성 (실행 금지: 사용자 별도 승인 전까지 실행하지 않는다)
//
// 실제 호출 경로 (coupon-service main 코드 확인, 5696a9d):
//   클라이언트 → gateway → coupon-service  POST /api/v1/shop-coupons/{shopCouponId}/claims  (본문 없음)
//   UserCouponClaimFacade.claimGeneralCoupon
//     1) Redis 쇼핑몰 쿠폰 락 lock:shop-coupon:claim:{shopCouponUuid} (SET NX, LEASE 5초, 대기 15초, 재시도 20ms)
//     2) 트랜잭션: getClaimTarget → increaseIssuedQuantity (조건부 UPDATE, 재고 초과 차단)
//        → userCouponCommandService.claim (사용자별 제한 검사)
//     3) 커밋 후 락 해제
//   LIVE 쿠폰(STEP 3-A)과 달리 이 경로는 shop_coupon 행에 PESSIMISTIC_WRITE를 쓰지 않는다.
//
// 응답: 성공 201 (ApiResponses.created), 본문 data는 UserCouponClaimResponse (필드 구조는 실행 전 확인 필요)
//
// 테스트 설계: shared-iterations로 요청 수를 정확히 REQUEST_COUNT건으로 고정한다.
//   - SAME_USER=0: 요청마다 다른 토큰 → 재고 경합
//   - SAME_USER=1: 한 토큰으로만 요청 → 사용자 중복 발급 방지
// 주의: 이 경로의 응답 본문 코드 값은 구현 확인 전이므로 HTTP 상태와 본문 일부만 기록한다.

import http from 'k6/http';
import exec from 'k6/execution';
import { Counter, Trend } from 'k6/metrics';
import { SharedArray } from 'k6/data';

const BASE = __ENV.BASE_URL || 'http://8.230.5.198:8080';
const SHOP_COUPON_ID = __ENV.SHOP_COUPON_ID; // shop_coupon_uuid (일반 쿠폰)
const VUS = parseInt(__ENV.VUS || '5', 10);
const REQUEST_COUNT = parseInt(__ENV.REQUEST_COUNT || '5', 10);
const MAX_DURATION = __ENV.MAX_DURATION || '5m';
const SAME_USER = __ENV.SAME_USER === '1';
// 단계마다 다른 사용자 집합을 쓰도록 토큰 시작 위치를 옮긴다 (1인 1개 제한 때문에 이전 단계와 겹치면 결과가 왜곡된다)
const TOKEN_OFFSET = parseInt(__ENV.TOKEN_OFFSET || '0', 10);
// USERS>0이면 요청 i를 사용자 (i % USERS)로 보낸다. 사용자마다 같은 쿠폰에 여러 요청을 동시에 보내 중복 방지를 검증한다.
const USERS = parseInt(__ENV.USERS || '0', 10);
const TOKEN_FILE = __ENV.TOKEN_FILE || '../tokens/tokens10k.csv';

const tokens = new SharedArray('tokens', () =>
  open(TOKEN_FILE)
    .split('\n')
    .filter((l) => l.trim().length > 0)
    .map((l) => l.split(',')[1]),
);

const created = new Counter('general_coupon_created');          // 201
const okNotCreated = new Counter('general_coupon_ok_no_create'); // 200 (재요청 등 기존 발급 응답으로 보이는 경우)
const httpFailed = new Counter('general_coupon_http_failed');   // 상태 코드별 (status 태그)
const networkFailed = new Counter('general_coupon_network_failed'); // 응답 없음 (error_code 태그)
const claimLatency = new Trend('general_coupon_claim_ms', true);

export const options = {
  scenarios: {
    general_coupon_claim: {
      executor: 'shared-iterations',
      vus: VUS,
      iterations: REQUEST_COUNT,
      maxDuration: MAX_DURATION,
    },
  },
  // 임계값 판정은 데이터 정합성 검증(재고·발급 이력)과 함께 본다.
  thresholds: {
    general_coupon_claim_ms: ['p(95)<500', 'p(99)<1000'],
  },
  summaryTrendStats: ['avg', 'min', 'med', 'p(90)', 'p(95)', 'p(99)', 'max'],
};

export default function () {
  if (!SHOP_COUPON_ID) {
    throw new Error('SHOP_COUPON_ID 환경변수가 필요하다');
  }
  const i = exec.scenario.iterationInTest;
  let token;
  if (USERS > 0) token = tokens[(TOKEN_OFFSET + (i % USERS)) % tokens.length];
  else token = SAME_USER ? tokens[0] : tokens[(TOKEN_OFFSET + i) % tokens.length];

  const res = http.post(`${BASE}/api/v1/shop-coupons/${SHOP_COUPON_ID}/claims`, null, {
    headers: { Authorization: `Bearer ${token}` },
    tags: { name: 'general_coupon_claim' },
  });
  claimLatency.add(res.timings.duration);

  if (res.status === 0) {
    networkFailed.add(1, { error_code: String(res.error_code || 'unknown') });
    return;
  }
  if (res.status === 201) {
    created.add(1);
  } else if (res.status === 200) {
    okNotCreated.add(1);
  } else {
    // 409 COUPON4090(이미 받은 쿠폰)과 COUPON4091(재고 소진), COUPON4092(락 대기 초과)를 구분해 기록한다
    const code = res.json('code') || 'NO_CODE';
    httpFailed.add(1, { status: String(res.status), code: String(code) });
  }
}
