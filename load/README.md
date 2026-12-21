# LIVE PICK 부하 테스트

계획 원문: [LIVE PICK 실시간 기능 부하 테스트 계획 및 성능 검증 기준](https://app.notion.com/p/439c740d6de781679f03e182d95f5559)

## 구성

| 경로 | 내용 |
|---|---|
| `k6/stage.js` | 단계별 k6 시나리오 (라이브 조회, 시청자 입장·heartbeat·퇴장, 쿠폰 발급) |
| `templates/` | 계획 문서의 결과 템플릿 (공통 모니터링, Smoke, Load, Stress, Spike, Soak, Recovery, Concurrency) |
| `runs/` | 실행마다 템플릿을 채운 결과 (`runs/<날짜>-<단계>.md`) |

## 환경 (GCP, 프로젝트 `project-98e49d44-acba-47e8-954`, zone `asia-northeast3-a`, 2026-12-21 확인)

- 앱 VM `livepick-app` (내부 10.178.0.3, 외부 34.50.59.117): 라이브·쿠폰·샵·상품·게이트웨이·Eureka·인증, nginx-rtmp
- DB VM `livepick-db` (내부 10.178.0.4, 외부 34.158.199.177): MySQL, MongoDB, Redis, Kafka (2 vCPU, 7.8GB)
- 부하 생성기 `livepick-k6` (내부 10.178.0.2, 외부 34.158.211.15): k6 v2.4.0
- 부하는 내부 주소로 건다. 방화벽에 8080·8088 공개 규칙이 없어서 외부 IP는 응답하지 않는다.
  - 게이트웨이 `http://10.178.0.3:8080`, HLS `http://10.178.0.3:8088/hls/<liveId>.m3u8`
- 접속: `gcloud compute ssh <VM> --zone asia-northeast3-a --project project-98e49d44-acba-47e8-954`

## 이전 환경과의 차이 (2026-12-21)

- 2026-12-17~18 결과의 IP(`8.230.5.198`, `34.158.200.254`)와 `~/load` 경로는 현재 환경에 없다. 이전 VM은 사라졌다.
- k6 VM에는 토큰 파일이 없다. 가상 사용자 토큰(`tokens/`)은 다시 발급해야 한다.
- 방송 ID `7db11786-…`(STEP 1·2용)은 현재 DB에 없다. 현재 RUNNING 방송은 `c1000000-0000-4000-8000-000000000001`(k6 synthetic live) 하나다.

## 제외 범위

검색, 알림, 주문은 이번 테스트에서 제외한다 (계획 1번 항목).

## 알려진 제약

- 인증 서비스(`user-auth-service`)가 `cmd_identity` 스키마의 Flyway 이력 테이블 부재로 기동 실패한다. 이 PC에 소스가 없어 고치지 못했다. 가상 사용자 토큰은 게이트웨이 JWT 시크릿으로 직접 발급했다 (테스트 환경 한정). 토큰 파일은 `.gitignore`로 제외한다.
- 판매자 상세 API(`GET /api/v1/seller/shops/{shopId}/lives/{liveId}`)는 샵 권한을 확인하지 않는다. 부하 대상이 아니라 수정하지 않았다.
- 부하 생성기와 앱 서버가 같은 e2-standard-2 한 대에 쌓여 있지 않도록 k6는 별도 VM에서 실행한다.

## 실행

```bash
# k6 VM에서
k6 run -e BASE=http://10.178.0.3:8080 -e LIVE_ID=<liveId> -e VUS=5 -e DURATION=3m k6/stage.js
```

결과는 `runs/`에 같은 이름으로 정리한다. 원본 JSON(`--summary-export`)은 `runs/raw/`에 둔다.
