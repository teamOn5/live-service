# LIVE PICK 부하 테스트

계획 원문: [LIVE PICK 실시간 기능 부하 테스트 계획 및 성능 검증 기준](https://app.notion.com/p/439c740d6de781679f03e182d95f5559)

## 구성

| 경로 | 내용 |
|---|---|
| `k6/stage.js` | 단계별 k6 시나리오 (라이브 조회, 시청자 입장·heartbeat·퇴장, 쿠폰 발급) |
| `templates/` | 계획 문서의 결과 템플릿 (공통 모니터링, Smoke, Load, Stress, Spike, Soak, Recovery, Concurrency) |
| `runs/` | 실행마다 템플릿을 채운 결과 (`runs/<날짜>-<단계>.md`) |

## 환경 (GCP, 2026-12-17 기준)

- 앱 VM `livepick-app` (10.178.0.2, 8.230.5.198): 라이브·쿠폰·샵·상품·게이트웨이·Eureka, nginx-rtmp
- DB VM `livepick-db` (10.178.0.3): MySQL, MongoDB, Redis, Kafka + exporter (mysqld 9104, mongodb 9216, redis 9121, node 9100)
- 부하 생성기 `livepick-k6` (10.178.0.4, 34.158.200.254): k6 v2.4.0
- 공개 주소: 게이트웨이 `http://8.230.5.198:8080`, HLS `http://8.230.5.198:8088/hls/<liveId>.m3u8`

## 제외 범위

검색, 알림, 주문은 이번 테스트에서 제외한다 (계획 1번 항목).

## 알려진 제약

- 인증 서비스(`user-auth-service`)가 `cmd_identity` 스키마의 Flyway 이력 테이블 부재로 기동 실패한다. 이 PC에 소스가 없어 고치지 못했다. 가상 사용자 토큰은 게이트웨이 JWT 시크릿으로 직접 발급했다 (테스트 환경 한정). 토큰 파일은 `.gitignore`로 제외한다.
- 판매자 상세 API(`GET /api/v1/seller/shops/{shopId}/lives/{liveId}`)는 샵 권한을 확인하지 않는다. 부하 대상이 아니라 수정하지 않았다.
- 부하 생성기와 앱 서버가 같은 e2-standard-2 한 대에 쌓여 있지 않도록 k6는 별도 VM에서 실행한다.

## 실행

```bash
# k6 VM에서
k6 run -e BASE=http://8.230.5.198:8080 -e LIVE_ID=<liveId> -e VUS=5 -e DURATION=3m k6/stage.js
```

결과는 `runs/`에 같은 이름으로 정리한다. 원본 JSON(`--summary-export`)은 `runs/raw/`에 둔다.
