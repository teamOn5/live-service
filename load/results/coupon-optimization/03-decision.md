# 쿠폰 발급 개선 결정 (2026-12-21)

## 결정
- **개선안 확정: 락 범위 `COUPON_USER` + 재고 UPDATE 마지막 순서 `STOCK_LAST`.**
- **묶음 발급(STOCK_BATCH): 보류.** 코드는 GitHub에도 이 PC에도 없다(이전 PC에만 있고 미커밋). 구현하지 않는다.

## 근거 (측정 결과, live-service perf의 `load/results/coupon-claim/SUMMARY-stock-order.md`)
| 실행 | 락 범위 | 재고 순서 | p95 | 행 잠금 대기 |
|---|---|---|---|---|
| C2-COUPON_USER-1000 | COUPON_USER | 재고 먼저 | 16.6s | 999 |
| C3-COUPON_USER-1000-STOCKLAST | COUPON_USER | 재고 마지막 | 9.3s | 969 |
| C2-COUPON-1000 | COUPON | 재고 먼저 | 26.9s | 0 |
| C3-COUPON-1000-STOCKLAST | COUPON | 재고 마지막 | 27.4s | 0 |

- COUPON 범위는 쿠폰 단위 락이 이미 직렬화하므로 재고 순서가 효과가 없다.
- COUPON_USER + 재고 마지막이 가장 좋다(p95 약 44% 감소). 정합성은 모든 실행에서 유지됐다.
- 커밋 비용 가설은 기각(flush=2로 약 7%). 샤딩은 초과 발급 위험 때문에 보류.

## 묶음 발급을 보류하는 이유
- 현재 최선안 위에 예약 큐, 대기 트랜잭션, 실패 시 되돌리기 같은 복잡도가 더해진다.
- 효과는 COUPON_USER 범위에서만 기대된다. 측정 전에는 이득이 확인되지 않는다.
- 같은 사용자 중복 요청 시 짧은 순간 재고가 실제보다 적게 보이는 한계가 있다.

## 남은 확인 사항
- 1인 1매 제한은 같은 사용자가 같은 락을 써야 보장된다. COUPON_USER 범위에서 이 전제가 1000건 재현에서 깨지지 않았는지는 integrity 결과로 확인됐다(사용자당 최대 1매).
- 응답 코드별 집계(락 대기 초과 COUPON4092 등)는 아직 없다.

## 적용 방법 (설정만 변경, 코드 변경 없음)
- 쿠폰 컨테이너 환경변수: `COUPON_CLAIM_LOCK_SCOPE=COUPON_USER`, `COUPON_CLAIM_STOCK_UPDATE_ORDER=STOCK_LAST`.
- 테스트 환경에서 먼저 적용하고, 운영 적용은 별도 승인.

## 참고
- 미커밋 변경 11개(coupon-service)는 폐기했다. 백업 패치: `…/scratchpad/coupon-service-uncommitted-20261221092817.patch`.
- coupon-service `perf` 브랜치 헤드는 eff1c0d(PR #79 머지). `chore/coupon-claim-validation` 원격 브랜치는 현재 없다(머지 후 삭제된 것으로 보인다).
