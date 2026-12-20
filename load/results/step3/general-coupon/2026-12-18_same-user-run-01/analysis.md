# STEP 3-B 같은 사용자 중복 요청 (same-user-run-01)

## 1. 실행 환경
| 항목 | 값 |
|---|---|
| 실행 시각 (UTC) | 2026-12-18 05:5x (k6 VM 실행) |
| 테스트 쿠폰 | `1a11625b-d857-4701-8d25-7404b1255ccb` (GENERAL, 재고 1,000, 1인 1개) |
| 요청 | 동일 토큰 1개(계정 0번), 50건 동시 (VUS=50, REQUEST_COUNT=50, SAME_USER=1) |
| 스크립트 | load/scripts/step3b-general-coupon.js |
| 원본 결과 | k6 VM `~/load/runs/step3/general-coupon/same-user-run-01/` (summary.json, points.json, k6.log) |

## 2. 결과
| 항목 | 값 |
|---|---|
| 201 발급 | 1 |
| 409 거절 | 49 (코드 COUPON4090 "이미 받은 쿠폰입니다") |
| 기타 | 0 |

## 3. 정합성 (DB)
| 항목 | 기대 | 실제 | 판정 |
|---|---|---|---|
| shop_coupon.issued_quantity | 1 | 1 | 일치 |
| user_coupon 행 수 | 1 | 1 | 일치 |
| 사용자 수 (distinct) | 1 | 1 | 일치 |
| 중복 발급 | 0 | 0 | 통과 |

## 4. 판정
- **PASS**: 1인 1개 제한이 동시 50건에서도 지켜졌다. 중복 발급 없음.
- 한계: 이번 테스트는 응답 시간을 판정 기준으로 삼지 않았다. 49건 거절의 응답 지연은 k6 요약에 있다.
