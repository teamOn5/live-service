import http from 'k6/http';
import { check, sleep } from 'k6';
import { Counter } from 'k6/metrics';
import { SharedArray } from 'k6/data';

const BASE = __ENV.BASE || 'http://8.230.5.198:8080';
const LIVE_ID = __ENV.LIVE_ID;
const COUPON_ID = __ENV.COUPON_ID || '';
const VUS = parseInt(__ENV.VUS || '1', 10);
const DURATION = __ENV.DURATION || '3m';
const TOKEN_FILE = __ENV.TOKEN_FILE || '../tokens/tokens.csv';

const tokens = new SharedArray('tokens', () =>
  open(TOKEN_FILE)
    .split('\n')
    .filter((line) => line.trim().length > 0)
    .map((line) => {
      const [accountId, token] = line.split(',');
      return { accountId, token };
    }),
);

const viewerEnterOk = new Counter('viewer_enter_ok');
const viewerEnterFail = new Counter('viewer_enter_fail');
const couponIssued = new Counter('coupon_claim_issued');
const couponAlready = new Counter('coupon_claim_already');
const couponSoldOut = new Counter('coupon_claim_rejected');
const coupon5xx = new Counter('coupon_claim_5xx');

export const options = {
  scenarios: {
    live_flow: {
      executor: 'constant-vus',
      vus: VUS,
      duration: DURATION,
    },
  },
  thresholds: {
    http_req_failed: ['rate<0.01'],
    'http_req_duration{name:live_detail}': ['p(95)<500', 'p(99)<1000'],
    'http_req_duration{name:live_list}': ['p(95)<500', 'p(99)<1000'],
    'http_req_duration{name:coupon_claim}': ['p(95)<500', 'p(99)<1000'],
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

export default function () {
  const user = tokens[(__VU - 1) % tokens.length];
  const device = `k6-${__VU}`;

  const list = http.get(`${BASE}/api/v1/lives?page=0&size=5`, { tags: { name: 'live_list' } });
  check(list, { 'live list 200': (r) => r.status === 200 });

  if (!LIVE_ID) {
    sleep(1);
    return;
  }

  const detail = http.get(`${BASE}/api/v1/lives/${LIVE_ID}`, {
    headers: auth(user, device),
    tags: { name: 'live_detail' },
  });
  check(detail, { 'live detail 200': (r) => r.status === 200 });

  const enter = http.post(`${BASE}/api/v1/lives/${LIVE_ID}/viewer-sessions`, '{}', {
    headers: auth(user, device),
    tags: { name: 'viewer_enter' },
  });
  if (enter.status === 200) {
    viewerEnterOk.add(1);
  } else {
    viewerEnterFail.add(1);
  }

  for (let i = 0; i < 2; i++) {
    sleep(5);
    http.put(`${BASE}/api/v1/lives/${LIVE_ID}/viewer-sessions/me/heartbeat`, null, {
      headers: auth(user, device),
      tags: { name: 'viewer_heartbeat' },
    });
  }

  if (COUPON_ID) {
    const claim = http.post(
      `${BASE}/api/v1/lives/${LIVE_ID}/coupon-claims`,
      JSON.stringify({ couponIds: [COUPON_ID] }),
      { headers: auth(user, device), tags: { name: 'coupon_claim' } },
    );
    if (claim.status >= 500) {
      coupon5xx.add(1);
    } else if (claim.status === 200) {
      const body = claim.body || '';
      if (body.includes('ALREADY_ISSUED')) couponAlready.add(1);
      else if (body.includes('ISSUED')) couponIssued.add(1);
      else couponSoldOut.add(1);
    } else {
      couponSoldOut.add(1);
    }
  }

  http.del(`${BASE}/api/v1/lives/${LIVE_ID}/viewer-sessions/me`, null, {
    headers: auth(user, device),
    tags: { name: 'viewer_leave' },
  });
  sleep(1);
}
