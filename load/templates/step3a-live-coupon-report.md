# STEP 3-A LIVE 쿠폰 발급 동시성 보고서 (템플릿)

> Run 하나 = 독립 폴더 `load/results/step3/live-coupon/YYYY-MM-DD_run-NN/`. 기존 결과는 덮어쓰지 않는다.
> 실행 승인은 Run마다 따로 받는다. 일반 쿠폰(STEP 3-B) 승인과 섞지 않는다.

## 1. 실행 환경
| 항목 | 값 |
|---|---|
| Run ID / 실행 시각 (KST, UTC) | |
| 테스트 쿠폰 (shop_coupon_uuid, coupon_type=LIVE) | |
| 시작 재고 (total_quantity) / 시작 발급 수 (issued_quantity) | |
| 테스트 LIVE ID (RUNNING, 쿠폰 잠금 해제 여부) | |
| 요청 수 (REQUEST_COUNT) / 동시 실행자 수 (VUS) | |
| 사용자 방식 (분산 SAME_USER=0 / 단일 사용자 SAME_USER=1) | |
| coupon-service 이미지 / commit | kwonjinho/coupon-service:5696a9d (main 기준, develop 차이 확인 필요) |
| live-service 이미지 / commit | |
| MySQL / Redis 버전 | |
| k6 버전 / 실행 위치 | |

## 2. 구현 확인 결과 (실행 전 확인된 사실)
- 호출 경로: 클라이언트 → live-service `POST /api/v1/lives/{id}/coupon-claims` → coupon-service `POST /internal/v1/shop-coupons/{id}/claims`
- 동시성 제어: **Redis 쇼핑몰 쿠폰 락**(`lock:shop-coupon:claim:{uuid}`, LEASE 5초, 대기 15초) → 트랜잭션 안에서 **shop_coupon 행 PESSIMISTIC_WRITE** → 발급 → 커밋 후 락 해제
- 중복 방지: `user_coupon.issue_request_id` UNIQUE + 사용자별 제한 검사
- 지침과의 차이: 지침은 LIVE를 "DB 비관적 락만"으로 가정했으나, 코드는 Redis 락을 먼저 잡는다. 결과 해석에 이 구조를 반영한다.
- LEASE 5초가 트랜잭션 시간보다 짧으면 다른 요청이 커밋 전 데이터를 볼 수 있다 (코드 주석 명시). 실제 트랜잭션 시간은 측정하지 않았다 → 확인 필요.

## 3. 발급 결과
| 항목 | 값 |
|---|---|
| 총 요청 수 | |
| ISSUED | |
| ALREADY_ISSUED | |
| 기타 결과 (본문 값별) | |
| HTTP 상태별 실패 (status) | |
| 응답 없음 (error_code별) | |
| 성공률 (ISSUED ÷ 요청) | |
| 평균 / P90 / P95 / P99 / 최대 응답 시간 | |
| RPS | |

## 4. 정합성 검증 (테스트 전·후 DB 비교, 필수)
| 항목 | 테스트 전 | 테스트 후 | 판정 |
|---|---|---|---|
| shop_coupon.issued_quantity 증가량 | | | 기대: ISSUED 건수와 같음 |
| total_quantity 초과 발급 (issued > total) | | | 기대: 0 |
| user_coupon 신규 행 수 | | | 기대: ISSUED 건수와 같음 |
| 같은 사용자·쿠폰 중복 행 | | | 기대: 0 |
| 재고 차감 없이 생긴 발급 행 | | | 기대: 0 |
| 발급 행 없이 증가한 재고 | | | 기대: 0 |

검증하지 못한 항목은 성공으로 처리하지 않는다.

## 5. 동시성 제어 지표
| 항목 | 값 | 수집 방법 |
|---|---|---|
| Redis 락 획득 대기 시간 | 미수집 | 로그 또는 지표 필요 |
| Redis 락 대기 타임아웃 (CLAIM_LOCK_BUSY) 수 | | coupon-service 로그 |
| DB Lock Wait / Deadlock | | MySQL 상태 조회 |
| Transaction Rollback 수 | | 로그 |
| 락 해제 누락 (키 잔존) | | Redis SCAN 잔여 키 |

## 6. 공통 모니터링 (common-metrics.md 기준)
- k6 VUs / RPS / 실패율 / 응답 시간
- coupon-service JVM CPU·Heap·Thread·HikariCP 대기
- MySQL Threads Running, Lock Wait, Slow Query
- Redis CPU·Memory·Commands/s·Connected Clients
- 수집 불가 항목은 `미수집`으로 표시한다.

## 7. 분석 (근거 없는 결론 금지)
1. 요청 증가에 따라 응답 시간이 어떻게 변했는가?
2. Redis 락 경합이 있었는가 (CLAIM_LOCK_BUSY 발생 여부)?
3. DB 행 잠금 대기가 있었는가?
4. 재고 초과 발급 또는 중복 발급이 있었는가?
5. 정합성이 테스트 전후에 일치하는가?
6. 다음 단계를 진행할 수 있는가?

## 8. 판정
- PASS / FAIL / NEEDS INVESTIGATION (사전 기준 없이 PASS 판정 금지)

## 9. 중단 기준 발생 여부
- 재고 초과 발급, 중복 발급, 재고·이력 불일치, Deadlock 급증, Connection Pool 고갈, Redis 연결 실패, 5xx 급증, OOM 중 하나라도 발생하면 즉시 중단하고 보고한다. 재고를 임의로 복구하지 않는다.
