# 쿠폰 성능 개선 1단계: 코드 흐름 확인 (읽기 전용)

> 확인 대상: `coupon-service` (저장소 `mackerel`, 배포 이미지 5696a9d = main 기준). 코드 수정·실행 없음.
> 주의: develop 기준 차이는 아직 확인하지 않았다.

## 1. 발급 흐름

### 1-A. 일반 쿠폰 (`POST /api/v1/shop-coupons/{id}/claims`, 공개)
`UserCouponClaimController` → `UserCouponClaimFacade.claimGeneralCoupon`
1. `validateLoggedIn`
2. **`RedisShopCouponIssueLock.executeWithLock`** (트랜잭션 밖)
   - 키 `lock:shop-coupon:claim:{shopCouponUuid}`, `SET NX`, LEASE 5초, 대기 15초, 재시도 20ms 간격
   - 실패 시 `CLAIM_LOCK_BUSY` (COUPON4092)
3. `transactionTemplate.execute` (트랜잭션 안)
   - `getClaimTarget` (읽기)
   - `increaseIssuedQuantity` (조건부 UPDATE: `issued_quantity < total_quantity`, 0행이면 SOLD_OUT)
   - `userCouponCommandService.claim`: `validatePerUserLimit`(COUNT) → `user_coupon` INSERT (`@Transactional`)
4. 커밋 후 락 해제 (token 비교 후 DEL, Lua 스크립트)

### 1-B. LIVE 쿠폰 (`live-service` → `POST /internal/v1/shop-coupons/{id}/claims`)
`InternalUserCouponController` → `UserCouponIssueFacade.issue`
1. **`executeWithLock`** (같은 Redis 락, 같은 키)
2. 트랜잭션 (`@Transactional`, 파사드 29행) 안에서
   - **`lockForIssue`: `shop_coupon` 행 `PESSIMISTIC_WRITE`** (`findByShopCouponUuidForUpdate`)
   - `findByIssueRequestId` (같은 요청 재확인, 멱등)
   - 분기: LIVE → `getIssueTarget` + `increaseIssuedQuantity` + `issue` / CLAIM → `claimInTransaction`
3. 커밋 후 락 해제

## 2. 확인된 사실

| 항목 | 일반 쿠폰 | LIVE 쿠폰 |
|---|---|---|
| Redis 쇼핑몰 쿠폰 락 | 사용 | 사용 (같은 키) |
| DB 행 잠금 (PESSIMISTIC_WRITE) | 없음 | 있음 (`lockForIssue`) |
| 재고 차감 | 조건부 UPDATE | 조건부 UPDATE (행 잠금 뒤) |
| 사용자당 제한 검사 | COUNT 후 INSERT (잠금 보호) | COUNT 후 INSERT (잠금 보호) |
| 중복 방지 DB 제약 | **없음** (`issue_request_id`는 CLAIM에서 null) | `issue_request_id` UNIQUE (요청 단위) |

## 3. 가설 검증 전 확인된 위험 (코드 근거)

1. **락이 두 겹이다 (LIVE 경로)**: 같은 쿠폰에 대해 Redis 락과 DB 행 잠금이 둘 다 직렬화를 한다. 같은 쿠폰이면 DB 잠금은 Redis 락 안에서 항상 단독이므로, 한쪽이 중복일 가능성이 있다. 가설 2의 근거.
2. **Redis 락 대기가 폴링 방식이다**: `setIfAbsent` 실패 후 20ms `sleep` 반복. 대기자 N명이면 초당 약 50N번의 SET 명령이 생긴다. 순서 보장이 없어 특정 요청이 오래 밀릴 수 있다 (15초 초과 시 COUPON4092). 가설 1의 근거.
3. **LEASE 5초와 트랜잭션 시간의 관계**: 락 점유 시간 = 트랜잭션 시간 + 커밋 시간. 부하가 커져 이 시간이 5초를 넘으면 락이 만료돼 다른 요청이 커밋 전 데이터를 볼 수 있다. 코드 주석도 이 위험을 적어 두었다. 실제 점유 시간은 측정된 적 없다.
4. **일반 쿠폰의 사용자 중복 방지가 락에만 의존한다**: DB에 `(shop_coupon_id, user_id)` 유니크 제약이 없다. 락 만료나 락 우회가 생기면 중복 발급이 DB 수준에서 막히지 않는다.
5. **커넥션 풀 기본값**: `spring.datasource.hikari` 설정이 없다 (기본 최대 10). DB 행 잠금을 기다리는 동안 커넥션을 점유하므로, 동시 트랜잭션이 10개를 넘으면 `Hikari Pending`이 생길 수 있다. 실측 필요.
6. **재고 0행 판정**: `increaseIssuedQuantity`가 0행이면 `SHOP_COUPON_SOLD_OUT`. 재고 소진과 다른 원인(조건 불일치)을 구분하는 로그는 없다.

## 4. 계측 위치 (제안, 아직 코드 수정 안 함)

| 구간 | 위치 (메서드) | 메트릭 이름 (제안) | 타입 |
|---|---|---|---|
| 락 대기 | `RedisShopCouponIssueLock.acquire` 시작~성공 | `coupon.lock.wait` | Timer |
| 락 점유 | `executeWithLock` 획득~해제 | `coupon.lock.hold` | Timer |
| 락 획득 결과 | `acquire` 성공/실패 | `coupon.lock.acquire` (result=success/timeout) | Counter |
| 락 해제 실패 | `executeWithLock` finally | `coupon.lock.release.failure` | Counter |
| DB 행 잠금 대기 | `lockForIssue` 전후 (LIVE 경로) | `coupon.db.lock.wait` | Timer |
| 트랜잭션 시간 | `transactionTemplate.execute` 전후 | `coupon.tx.duration` (path=general/live) | Timer |
| 재고 갱신 SQL | `increaseIssuedQuantity` | `coupon.sql.stock_update` | Timer |
| 발급 결과 | 파사드 결과 | `coupon.claim.result` (result=issued/already/sold_out/lock_busy/limit) | Counter |

라벨은 `path`, `result`, `lock_type`처럼 종류가 제한된 값만 쓴다. `couponId`, `userId`는 라벨에 넣지 않는다 (시계열 폭증).

## 5. 현재 상태

- `coupon-service`의 `build.gradle`에 `common-monitoring:0.1.2`가 있다. 이 라이브러리가 Prometheus 엔드포인트를 노출하는지는 **확인 필요** (라이브러리 소스가 작업 공간에 없다).
- `application.yaml`에 `management` 노출 설정은 health만 있다 (`show-details: always`). Prometheus 엔드포인트는 설정돼 있지 않다.
- Prometheus·Grafana는 현재 환경에 없다 (STEP 1 점검 결과).
- Hikari 설정 없음, Redis 설정은 호스트·포트·비밀번호만 있다.

## 6. 다음 단계 (승인 필요)

2단계는 **계측 코드 추가**다. 코드 변경과 재배포가 필요하므로 승인을 받아야 한다.
- 변경 범위(예상): `RedisShopCouponIssueLock`, `UserCouponIssueFacade`, `UserCouponClaimFacade`, `ShopCouponCommandServiceImpl`, `application.yaml` 노출 설정.
- 배포: coupon-service 이미지 재빌드 후 앱 VM 재기동 (쿠폰 서비스 잠깐 중단).
- 검증: 기존 1,000건 부하를 같은 조건으로 재현한 뒤 메트릭이 수집되는지 확인.
