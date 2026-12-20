# STEP 3-B 일반 쿠폰 발급 동시성 보고서 (템플릿)

> Run 하나 = 독립 폴더 `load/results/step3/general-coupon/YYYY-MM-DD_run-NN/`. 기존 결과는 덮어쓰지 않는다.
> 실행 승인은 Run마다 따로 받는다. LIVE 쿠폰(STEP 3-A) 승인과 섞지 않는다.

## 1. 실행 환경
| 항목 | 값 |
|---|---|
| Run ID / 실행 시각 (KST, UTC) | |
| 테스트 쿠폰 (shop_coupon_uuid, coupon_type=GENERAL) | |
| 시작 재고 (total_quantity) / 시작 발급 수 (issued_quantity) | |
| 요청 수 (REQUEST_COUNT) / 동시 실행자 수 (VUS) | |
| 사용자 방식 (분산 SAME_USER=0 / 단일 사용자 SAME_USER=1) | |
| coupon-service 이미지 / commit | kwonjinho/coupon-service:5696a9d (main 기준, develop 차이 확인 필요) |
| Redis / MySQL 버전 | |
| k6 버전 / 실행 위치 | |

## 2. 구현 확인 결과 (실행 전 확인된 사실)
- 호출 경로: 클라이언트 → gateway → coupon-service `POST /api/v1/shop-coupons/{id}/claims` (본문 없음, 성공 201)
- 동시성 제어: **Redis 쇼핑몰 쿠폰 락**(`lock:shop-coupon:claim:{uuid}`, SET NX, LEASE 5초, 대기 15초, 재시도 20ms) → 트랜잭션 → `increaseIssuedQuantity` 조건부 UPDATE → 커밋 후 락 해제
- DB 행 잠금(PESSIMISTIC_WRITE)은 이 경로에서 쓰지 않는다. STEP 3-A(LIVE)와 구분한다.
- 대기 15초 후 실패 시 `CLAIM_LOCK_BUSY` 예외.
- 응답 본문 `UserCouponClaimResponse`의 필드와 결과 코드 값은 실행 전 DTO 확인 필요 (스크립트는 HTTP 상태만으로 분류).
- LEASE 5초와 실제 트랜잭션 시간의 관계는 측정하지 않았다 → 확인 필요.

## 3. 발급 결과
| 항목 | 값 |
|---|---|
| 총 요청 수 | |
| 201 Created (발급) | |
| 200 OK (기존 발급으로 보이는 응답) | |
| 실패 HTTP 상태별 | |
| 응답 없음 (error_code별) | |
| 성공률 (201 ÷ 요청) | |
| 평균 / P90 / P95 / P99 / 최대 응답 시간 | |
| RPS | |

## 4. 락 경합 결과 (로그 기반)
| 항목 | 값 | 수집 방법 |
|---|---|---|
| CLAIM_LOCK_BUSY (대기 초과) 건수 | | coupon-service 로그 |
| 락 획득 대기 시간 분포 | 미수집 | 계측 필요 |
| 락 해제 누락 (키 잔존) | | Redis SCAN (lock:shop-coupon:claim:*) |

## 5. 정합성 검증 (테스트 전·후 DB 비교, 필수)
| 항목 | 테스트 전 | 테스트 후 | 판정 |
|---|---|---|---|
| shop_coupon.issued_quantity 증가량 | | | 기대: 201 건수와 같음 |
| total_quantity 초과 발급 | | | 기대: 0 |
| user_coupon 신규 행 수 | | | 기대: 201 건수와 같음 |
| 같은 사용자·쿠폰 중복 행 | | | 기대: 0 |
| 발급 행 없이 증가한 재고 | | | 기대: 0 |

## 6. 비교 기준 (과거 측정값, 이번 결과와 섞지 않는다)
- 과거 관측값: 재고 100, 요청 150, 발급 성공 92, 락 획득 실패 58, 잔여 재고 8.
- 이 값은 과거 실행에서 관측된 결과이며 목표나 보장 값이 아니다.
- 같은 조건(재고, 요청 수, 사용자 수)으로 재현하기 전에는 개선·악화로 단정하지 않는다.
- 비교 시 LIVE 쿠폰 결과와 직접 비교하지 않는다 (락 방식이 다르다).

## 7. 공통 모니터링 (common-metrics.md 기준)
- k6 VUs / RPS / 실패율 / 응답 시간
- coupon-service JVM CPU·Heap·Thread·HikariCP 대기
- Redis CPU·Memory·Commands/s·Connected Clients·Evicted/Expired Keys
- MySQL Threads Running, Lock Wait
- 수집 불가 항목은 `미수집`으로 표시한다.

## 8. 분석 (근거 없는 결론 금지)
1. 요청 증가에 따라 응답 시간이 어떻게 변했는가?
2. 락 대기 초과(CLAIM_LOCK_BUSY)가 발생했는가?
3. Redis가 병목이었는가?
4. 재고 초과 또는 중복 발급이 있었는가?
5. 정합성이 테스트 전후에 일치하는가?
6. 다음 단계를 진행할 수 있는가?

## 9. 판정
- PASS / FAIL / NEEDS INVESTIGATION (사전 기준 없이 PASS 판정 금지)

## 10. 중단 기준
- 재고 초과 발급, 중복 발급, 재고·이력 불일치, Redis 연결 실패, Redis Memory 급증, Connection Pool 고갈, 5xx 급증, OOM 중 하나라도 발생하면 즉시 중단하고 보고한다. 재고나 Redis 키를 임의로 복구·삭제하지 않는다.
