# 테스트 데이터 기록 (정리 대상)

> 테스트 중 만들거나 변경한 데이터를 기록한다. 정리는 사용자 승인 후에만 한다.
> 기존 실데이터(시드 외)는 건드리지 않았다.

## 쿠폰 (coupon_db.shop_coupon)
| shop_coupon_uuid | 유형 | 용도 | 재고 / 발급 | 상태 | 정리 |
|---|---|---|---|---|---|
| 7feeddd2-ec6f-43ee-8ae1-88250111d9ce | GENERAL | 잘못된 시각으로 생성 | 1000 / 0 | 판매자 API로 삭제 (200) | 완료 |
| ef0955d8-bd99-4ef8-b09f-f1df70f58ee3 | GENERAL | STEP 3-B run-01 | 1000 / 1000 | 재고 소진 | 대기 |
| ca867ed1-f7b8-4b86-9402-3bda9f888ba5 | LIVE | STEP 3-A run-01 (무효) | 1000 / 1000 | 재고 소진 | 대기 |
| 03b1b38b-5a6a-4100-b43f-98810e2f4dfd | LIVE | STEP 3-A run-02 | 1000 / 1000 | 재고 소진 | 대기 |
| 1a11625b-d857-4701-8d25-7404b1255ccb | GENERAL | 같은 사용자 테스트 | 1000 / 1 | 발급 중 | 대기 |
| 9f867643-f9db-47b3-9fa8-bfe5139f7993 | LIVE | 방송 연결 실패 (잘못된 방송 연결 후 교체) | 1000 / 0 | 방송에 연결되지 않음 | 대기 |

## 방송 (live_db.lives)
| live_uuid | 용도 | 상태 | 정리 |
|---|---|---|---|
| 7db11786-70c1-4e32-a9fa-00008f7a26d8 | 부하용 (STEP 1, STEP 2) | PAUSED (송출 종료) | 대기 |
| cc5901da-6cd2-47d9-8280-729096a1ae26 | 잘못된 쿠폰 연결 | 판매자 API로 종료 (200) | 완료 |
| ea1c5a12-6a83-4dfc-9d7d-78cf753bc498 | STEP 3-A run-01 | RUNNING (3시간 송출) | 대기 |
| 1be3687c-745e-405e-8c1a-405eee83b3d9 | STEP 3-A run-02 | RUNNING (3시간 송출) | 대기 |
| 99a4f401-dd25-4baf-9b66-0919f7ef9e8b 등 이전 방송 | 쿠폰 테스트 | 종료 | - |

## 사용자 데이터 (coupon_db.user_coupon)
- 테스트로 생긴 사용자 쿠폰 행: 1000 (ef0955d8) + 1000 (ca867ed1) + 1000 (03b1b38b) + 1 (1a11625b) + 앞 테스트 발급분.
- 이 계정들은 테스트용 시드 계정(buyer_accounts, MEMBER)이다.

## 기타
- 판매자 계정 토큰은 테스트 환경에서 로컬로 발급했다 (JWT 시크릿 사용). 작업 로그에 값이 남지 않도록 했다.
- Redis 비밀번호가 작업 로그에 한 번 출력됐다. 교체 권장.
- 게이트웨이 WebSocket 확장 테스트는 메모리 제한 상향 승인 대기 중이다.

## 목록 캐시 A/B 실험 (2026-12-21)
| 대상 | 내용 | 상태 | 정리 |
|---|---|---|---|
| `livepick_prod.live_reads` 문서 5,000건 | 제목 `LOADSEED-<번호>`, 기존 문서를 복제. 상태는 RUNNING/CREATED/PAUSED/TERMINATED/READY 순환 | 추가됨 (총 5,001건) | 대기. 승인 후 `db.live_reads.deleteMany({title: /^LOADSEED-/})` |
| 인덱스 `idx_deleted_createdAt_liveUuid` | 목록 정렬용 | 생성됨 | 유지 여부 승인 대기. 되돌리기: `dropIndex` |
| 인덱스 `idx_deleted_status` | count·aggregate 커버용 | 생성됨 | 유지 여부 승인 대기. 되돌리기: `dropIndex` |
| app VM `docker-compose.ab.yml`, `ab-set.sh` | 캐시 스위치 조작용 override | 현재 기본값(on) | 유지 여부 승인 대기 |
| 방송·쿠폰 테스트 데이터 | 이번 실험에서 새로 만들지 않음 | - | - |
