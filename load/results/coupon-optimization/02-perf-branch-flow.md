# 쿠폰 성능 개선: perf 브랜치 흐름 정리 (읽기 전용)

> 대상 저장소: `coupon-service` (C:\Users\G13\orca\workspaces\coupon-service\mackerel)
> 대상 브랜치: `origin/perf` (merge-base 422526b, 실험 커밋 9개 + 배포 워크플로우)
> 확인 방법: `git show origin/perf:<path>`, 체크아웃 없음

## 1. 체크아웃 보류 사유
- 작업 트리에 미커밋 변경 11개가 있다. 이 중 10개가 perf에서도 바뀐 파일이다 (controller, test, application.yaml).
- 이 변경은 이 작업에서 만든 것이 아니다. 체크아웃하면 충돌하거나 남의 작업이 perf 실험과 섞인다.
- 처리 방법(커밋/보관/폐기)은 사용자가 정해야 한다.

## 2. perf에서 바뀐 발급 흐름

`UserCouponClaimFacade.claimGeneralCoupon` (perf)
1. 락 키: `lockKey(userId, shopCouponUuid)`
   - 기본 `coupon.claim.lock-scope=COUPON` → `lock:shop-coupon:claim:{uuid}` (쿠폰 단위, 현재 운영과 같음)
   - `COUPON_USER` 선택 시 `…:{uuid}:{userId}` (사용자 단위)
2. `executeWithLock` → 트랜잭션(`coupon.claim.transaction` 타이머)
3. 재고 UPDATE 순서 `coupon.claim.stock-update-order`
   - 기본 `STOCK_FIRST` (기존): 재고 조건부 UPDATE → 정책 조회 → 사용자 쿠폰 저장
   - `STOCK_LAST` (실험): 읽기·사용자 쿠폰 저장 → 재고 UPDATE 마지막 (행 잠금 구간 축소)
   - 재고 UPDATE 타이머 `coupon.claim.stock.update`

`RedisShopCouponIssueLock` (perf) 계측
| 메트릭 | 측정 |
|---|---|
| `coupon.claim.lock.wait` | 락 획득 대기 (폴링 20ms) |
| `coupon.claim.lock.acquire` (tag result) | 획득 성공/실패 카운터 |
| `coupon.claim.lock.hold` | 획득 → 해제 시작 |
| `coupon.claim.lock.release` | 해제 시간 |
| `coupon.claim.transaction` | 트랜잭션 시간 |
| `coupon.claim.stock.update` | 재고 UPDATE 시간 |

- 1단계 문서에서 제안한 계측 대부분이 perf에 이미 들어 있다. 2단계(계측 추가)는 perf 코드를 쓰면 된다.
- 기본 설정(COUPON, STOCK_FIRST)은 운영과 같아서, 기준선 측정에 바로 쓸 수 있다.

## 3. 확인 필요 (코드에서 아직 확인 안 됨)
- perf의 `application.yaml`에 `coupon.claim.*` 키는 없다. 기본값은 `@Value` 기본값으로 적용된다. 환경변수로 바꿀 수 있는지는 배포 설정에서 확인이 필요하다.
- 메트릭을 외부에 노출하는 설정(Prometheus 엔드포인트)이 perf에 있는지 확인하지 못했다.
- LIVE 경로(`UserCouponIssueFacade`)의 `lockForIssue`(행 잠금)가 perf에서 바뀌었는지 이번에 확인하지 않았다.
- `COUPON_USER` 락 범위에서 재고 정합성은 조건부 UPDATE가 지킨다고 코드 주석에 있다. 사용자별 제한(1인 1개)은 같은 사용자가 같은 락을 써야 보장된다. 이 전제가 맞는지는 실험으로 확인해야 한다.

## 4. 배포 워크플로우 주의
- `.github/workflows/deploy-perf.yml`: `perf` 브랜치에 push되면 "Deploy (perf) to GCP"가 자동 실행된다.
- 따라서 perf에 push하는 순간 배포가 시작된다. 실험 설정을 push하기 전에 배포 대상 계정과 설정을 확인해야 한다.

## 5. 다음 할 일 (순서)
1. [사용자 결정] 미커밋 변경 11개 처리 방법 선택 (커밋 후 별도 브랜치 / 임시 보관 / 폐기).
2. [사용자 작업] 새 GCP 계정에 VM 세팅 (앱, DB, k6). 기존 계정 VM의 테스트 데이터·토큰은 이 계정에 없다. 결과 원본은 `load/runs/vm-raw/`에 보관돼 있다.
3. perf 체크아웃 후 배포 워크플로우 대상 확인 → perf 이미지를 새 GCP에 배포 (push 전 승인).
4. 계측 노출 확인: 메트릭이 실제로 조회되는지 (Prometheus/actuator 설정 확인).
5. 기준선: 기존 조건(일반 쿠폰, 1,000건, 재고 충분, 서로 다른 사용자)을 `COUPON`/`STOCK_FIRST`로 재현 → 응답·락 대기·트랜잭션 시간 측정.
6. 가설별 실험 (같은 조건으로 한 번에 하나만 변경):
   - 가설 1 (락 직렬화): 락 대기 비율이 전체 응답의 대부분인지.
   - 가설 2 (이중 직렬화, LIVE): 락 범위 `COUPON_USER`와 재고 순서 `STOCK_LAST`로 비교.
   - 가설 3 (SQL): 트랜잭션 안 SQL 시간 확인.
7. 각 실험마다 정합성(재고 초과 0, 중복 0, 발급 = 행 수) 확인. 정합성이 깨지면 성능 결과를 채택하지 않는다.
8. 결과는 `load/results/coupon-optimization/`에 실험별 폴더로 저장. 기존 결과는 덮어쓰지 않는다.

## 6. 하지 않은 것
- 체크아웃, 커밋, push, 배포 없음.
- 미커밋 변경 수정·폐기 없음.
- GCP 계정 변경 없음 (사용자가 직접 전환).
