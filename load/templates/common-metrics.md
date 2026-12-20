# 공통 모니터링 지표 체크리스트

> 수집하지 못한 항목은 `미수집`, 해당 없음은 `N/A`로 적는다. 추정치는 쓰지 않는다.
> 시점: 테스트 전 안정화 / 연결 증가 / 유지 / 발행 / 수신 / 종료 / 회복.
> 상세 템플릿은 `00-공통-지표.md`와 `01-유형별-템플릿.md`를 함께 본다.

| 영역 | 지표 | 수집 방법 | 상태 |
|---|---|---|---|
| k6 VM | VUs, 연결 수, 메시지 수, CPU, Memory, Network | k6 summary, `top` | |
| live-service (JVM) | CPU, Heap/Non-Heap, GC, Thread, WebSocket 세션 수, 예외 로그 | 컨테이너 로그, 지표 수집 체계 필요 | 미구축 |
| Redis | CPU, Memory, Connected Clients, Commands/s, Pub/Sub 채널 수, XLEN(live:chat:messages) | redis-cli (읽기 전용) | |
| MongoDB | Connections, OPS, 저장 건수(live_chat_messages) | mongosh (읽기 전용) | |
| 게이트웨이 | 연결 수, 5xx, 연결 거부 | 로그, 지표 수집 체계 필요 | 미구축 |
| Prometheus / Grafana | 전 항목 시계열 | 미구축 | 미구축 |
