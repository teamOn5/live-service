# 부하 테스트 결과 보관 규칙

- 실행마다 `load/results/{step}/YYYY-MM-DD_run-NN/` 폴더를 새로 만든다.
- 기존 결과는 덮어쓰거나 삭제하지 않는다.
- 필수 파일: `summary.json`, `k6-console.log`, `environment.md`, `common-metrics.md`, `analysis.md`(또는 STEP별 보고서), `evidence/`.
- 원본 포인트 파일(`points.json`)은 용량이 커서 부하 VM에만 두고, 결과 폴더에는 집계 결과를 남긴다.
- 현재 폴더:
  - `step1/2026-12-18_run-01/`: STEP 1 실행 결과 (5명~1,000명)
  - `step2/`: STEP 2 (아직 실행하지 않음)
