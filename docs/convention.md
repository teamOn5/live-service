# API · 에러 · 통신 규칙

## REST API

- RESTful로 설계하고, 리소스 이름은 복수형 명사를 쓴다.
- 응답은 `ApiResponses`로 만든 `ResponseEntity<ApiResponse<T>>`를 반환한다. 그래야 HTTP 상태 코드와 body의 `status`가 일치한다.
- 페이지네이션: 페이지 번호는 0부터, 기본 크기는 20. `PageConstants`를 쓰고 `PageResult`/`CursorResult`로 반환한다.
- springdoc api-docs 경로: `/api/live-service/v3/api-docs`

### 경로 규칙

| 구분 | 경로 | Controller 예 |
|---|---|---|
| 사용자(시청자) | `/api/v1/lives/**` | `LiveController` |
| 판매자 | `/api/v1/seller/shops/{shopId}/lives/**` | `SellerLiveController` |
| 관리자 | `/api/v1/admin/lives/**` | `AdminLiveController` |
| 내부(서비스 간) | `/internal/v1/lives/**` | `InternalLiveController` |

- 판매자, 관리자, 내부 API는 Controller를 분리한다. 모두 각 도메인의 `presentation/controller`에 둔다.
- 내부 API는 Gateway로 외부에 노출하지 않는 것을 전제로 한다.
- 판매자 API는 쇼핑몰 하위 리소스로 두고 `shopId`를 경로 변수로 받는다. Gateway는 `/api/v1/seller/shops/*/lives/**`를 live-service로 라우팅해야 한다.

### 판매자 API 권한 확인

- 조회(GET)는 쇼핑몰 관리자 권한을 확인하지 않는다. 판매자는 쇼핑몰 서비스의 내 쇼핑몰 목록(관리자 권한이 있는 쇼핑몰만 노출)에서 진입하고, 프론트가 진입 경로를 제한한다. 조회마다 shop-service를 호출하면 응답이 느려지기 때문이다.
- 생성·수정·삭제(POST, PUT, PATCH, DELETE)는 shop-service에 `shopId`와 `X-User-Id`를 보내 쇼핑몰 관리자인지 확인한 뒤 처리한다. 관리자가 아니면 403으로 응답한다.
  - 호출: `GET /api/v1/internal/shops/{shopUuid}/admins/{shopAdminId}/permissions`로 쇼핑몰 역할(`ShopRole`)을 받는다.
  - 역할: 관리자(`MEMBER`)와 오너(`OWNER`)는 생성·조회·수정을 할 수 있고, 삭제와 관리자 관리는 오너만 할 수 있다.
  - shop-service가 403·404로 응답하면 역할이 없는 것으로 보고 403(`COMMON4030`), 그 외 오류는 502(`COMMON5020`)로 응답한다.
  - 권한 확인은 Facade 흐름의 맨 앞에서 하고, 외부 호출이므로 락과 트랜잭션 밖에서 한다.
  - 로컬 프로필(`local`)에서는 shop-service 없이 확인할 수 있도록 항상 `OWNER`를 반환하는 구현을 쓴다(`@Profile("local")`, 실제 구현은 `@Profile("!local")`).
- 쇼핑몰 정지 여부는 쇼핑몰 화면에서 진입하는 흐름이라 확인하지 않는다.

### 파일 업로드

- 백엔드는 파일 본문을 받지 않고 S3에 올리지도 않는다. 이미지는 프론트가 Presigned PUT으로 S3에 직접 올린다.
- 흐름(`media` 모듈, 노션 "미디어 업로드" 문서 기준):
  1. `POST /api/v1/media/upload-url`로 발급받는다. 서버가 `PENDING` 미디어(`live_media`)를 저장하고 5분짜리 Presigned URL을 반환한다.
  2. 프론트가 응답의 `uploadUrl`과 `requiredHeaders`로 S3에 직접 PUT한다.
  3. `POST /api/v1/media/{uploadId}/complete`로 완료한다. 서버는 발급자(`X-User-Id`), 만료 여부, S3 객체(크기·Content-Type)를 발급 당시 값과 비교한 뒤 `COMPLETED`로 바꾼다. 완료된 건을 다시 요청하면 같은 결과를 반환한다.
  4. 생성·수정 API에는 파일 대신 `mediaId`를 보낸다.
  - 완료하지 않은 `PENDING` 건과 S3 객체는 만료 후 정리한다. 이 정리 작업은 아직 구현하지 않았다.
  - `local` 프로필은 Presigned 업로드를 지원하지 않는다. 이 흐름은 `dev`, `prod`(S3)에서만 동작한다.
  - 파트: JSON 본문은 `request`, 파일은 용도별 이름(예: `thumbnail`, `hostProfileImages`)으로 받는다.
  - 여러 파일 중 일부만 특정 항목에 연결해야 하면 JSON에 파일 순번(예: `profileImageIndex`)을 둔다. 순번이 범위를 벗어나거나, 중복되거나, 연결되지 않은 파일이 있으면 400으로 응답한다.
- presentation은 `MultipartFile`을 application DTO(`ImageUpload`)로 바꿔서 넘긴다. application은 `MultipartFile`에 의존하지 않는다.
- 파일 저장소는 `media/application/client`의 포트 뒤에 둔다. `local`, `test` 프로필은 로컬 폴더, `dev`, `prod` 프로필은 S3를 쓴다. 구현은 `media/infrastructure/{local, s3}`에 둔다.
- 생성 검증을 통과한 뒤에 업로드하고, 저장이나 커밋이 실패하면 올린 파일을 삭제한다.

## 동시성

조회한 값으로 판단한 뒤 저장하는 규칙(개수 제한, 중복 검사, 일정 겹침, 상태 전이)은 동시 요청에서 깨질 수 있다. `@Transactional`만으로는 막을 수 없다.

- 이런 규칙은 락이나 DB 유니크 제약으로 보호한다.
  - 같은 대상에 대한 검사와 저장은 대상 단위 락(예: 쇼핑몰 단위 Redis 락 `LiveCreateLock`) 안에서 한다.
  - 락 안에서 트랜잭션을 열고 커밋한 뒤에 락을 푼다. 커밋 전에 락을 풀면 다음 요청이 저장 전 데이터를 보게 된다.
  - 락에는 TTL을 두고, 해제할 때는 내가 잡은 락인지(토큰) 확인한다.
  - 락을 잡지 못하면 409로 응답한다.
  - 외부 서비스 호출(Feign)은 락 밖에서 한다.
- 카운터처럼 값을 더하거나 빼는 수정은 읽고 쓰지 말고 원자적 증가(Redis `INCR`, `UPDATE ... SET count = count + 1`)나 낙관적 락(`@Version`)을 쓴다.
- 상태 전이는 현재 상태를 조건으로 거는 UPDATE(`WHERE status = ?`)나 낙관적 락으로 한쪽만 성공하게 한다.
- 생성·수정 작업에는 아래 중 해당하는 동시성 테스트를 반드시 추가한다. 작성 방법은 [code-style.md](code-style.md#동시성-테스트)에 있다.

| 항목 | 확인할 것 | 예 |
|---|---|---|
| 개수 제한 경합 | 제한 개수 N보다 많은 요청을 동시에 보내면 정확히 N개만 저장되고 나머지는 409 | 예정 라이브 3개, 하루 2개 |
| 중복 제출 | 같은 요청이 동시에 두 번 오면 하나만 생성 | 생성 버튼 연타 |
| 갱신 손실 | 같은 값을 동시에 수정해도 변경이 사라지지 않음 | 시청자 수, 좋아요 수 |
| 상태 전이 경합 | 서로 다른 전이가 동시에 일어나면 한쪽만 성공 | 방송 시작과 취소, 자동 취소와 시작 |
| 락 경계 | 커밋 뒤에 락이 풀리고, TTL 만료나 해제 실패에도 규칙이 지켜짐 | 생성 락 |
| 보상 처리 | 외부 저장(파일 업로드 등) 뒤 DB 저장이 실패하면 외부 저장을 되돌림 | 업로드한 이미지 삭제 |

## 에러 처리

- 비즈니스 예외는 항상 `BusinessException`을 쓴다.
- LIVE 전용 에러는 `LiveErrorCode` enum(`ErrorCode` 구현)에 정의한다. 처음 필요할 때 `domain` 패키지에 만든다.
  - 상수명: 대문자 SNAKE_CASE
  - 코드: `LIVE` + HTTP 상태 3자리 + 순번 1자리. 예: `LIVE4040`(NOT_FOUND), `LIVE4090`(CONFLICT)
  - 같은 상태의 1자리 순번(0~9)이 다 차면 2자리 순번(10~99)을 쓴다. 예: `LIVE40910`. 공통 모듈 `ErrorCodeValidator`는 순번 0~2자리를 허용한다.
  - 새 코드를 만들기 전에 뜻이 같은 기존 코드(예: `DUPLICATE_LIVE_ITEM`, `INVALID_LIVE_STATUS_TRANSITION`)를 재사용할 수 있는지 먼저 확인한다.
  - 코드의 상태값 3자리는 `status()`와 같아야 한다. status는 400~599 범위, 코드는 중복 불가
  - 코드는 도메인별 enum(`LiveErrorCode`, `LiveProductErrorCode` 등)을 모두 합쳐 중복되면 안 된다. `ErrorCodeValidator`는 enum 하나 안에서만 중복을 검사하므로 새 코드를 넣을 때 `"LIVE{코드}"`로 전체 검색한다.
  - 테스트에서 `ErrorCodeValidator.validate(LiveErrorCode.values())`로 검증한다.
- `detail`은 로그용이다. 사용자 응답에는 `errorCode.message()`가 쓰인다.
- 잘못된 입력, 권한, 외부 서비스 오류 같은 공통 상황에는 `CommonErrorCode`를 쓴다.

## 내부 API / FeignClient

- `@EnableFeignClients`는 `LiveServiceApplication`에 선언되어 있다.
- 외부 서비스 호출은 `application/client`에 인터페이스(예: `ShopAuthorizationClient`)를 두고, Service는 이 인터페이스에만 의존한다.
- FeignClient(`@FeignClient` 인터페이스)와 이를 감싸 `application/client` 인터페이스를 구현하는 어댑터는 `infrastructure/client`에 둔다.
- 호출 대상은 Eureka 서비스 이름으로 지정한다. 예: `@FeignClient(name = "user-service")`
- 내부 API와 FeignClient는 `ApiResponse`로 감싸지 않고 DTO를 `ResponseEntity<DTO>`로 바로 주고받는다. 본문이 필요 없으면 `ResponseEntity<Void>`를 쓴다. 상태 코드로 결과를 구분한다.
- 내부 API의 에러는 `BusinessException`과 공통 예외 처리로 응답하고, 내부 서비스의 에러 코드는 호출한 서비스에 그대로 전파한다.
- 예외: Nginx-RTMP 콜백은 Nginx가 상태 코드와 `Location`만 보므로 송출 시작(`call=publish`)을 302 리다이렉트(`ResponseEntity<Void>`)로 응답한다.

## WebSocket (STOMP)

설정: `livestream/infrastructure/websocket/WebSocketConfig` (채팅 채널을 담당하는 `livestream` 도메인에 둔다)

| 항목 | 값 |
|---|---|
| 연결 엔드포인트 | `/ws` |
| 클라이언트 → 서버 | `/app/**` (`@MessageMapping`) |
| 브로드캐스트 구독 | `/topic/**` |
| 개인 메시지 구독 | `/queue/**` |

- 브로커는 Spring 내장 simple broker다. 인스턴스 간 전달은 Redis Pub/Sub으로 한다. Redis 채널 이름이 STOMP 목적지(`/topic/lives/{id}`, `/topic/lives/{id}/seller`)와 같고, 각 인스턴스가 구독해 자기 클라이언트에 전달한다. 이벤트 `seq`는 Redis `INCR live:{id}:seq`로 만든다.
- 핸드셰이크 인증: 브라우저는 `Authorization` 헤더를 붙일 수 없으므로 토큰은 `Sec-WebSocket-Protocol`로 받는다. 클라이언트는 `v12.stomp`와 토큰을 함께 보낸다. 게이트웨이는 토큰을 검증하고 `X-Account-Id`를 넣은 뒤, `Sec-WebSocket-Protocol`에서 토큰을 떼고 `v12.stomp`만 upstream에 넘긴다. 서버는 `X-Account-Id`로 사용자를 정하고, 서브프로토콜은 STOMP 기본값을 쓴다.
- 허용 Origin은 아직 설정하지 않았다(동일 출처만 허용). 프론트엔드 도메인이 정해지면 `setAllowedOriginPatterns`를 추가한다.
- 메시지 핸들러(`@MessageMapping`)는 HTTP Controller와 같이 각 도메인의 `presentation/controller`에 둔다.

## Kafka

- 설정: `application.yaml`의 `spring.kafka`
  - 접속 주소: `SPRING_KAFKA_BOOTSTRAP_SERVERS`
  - consumer group: `live-service`
  - key와 value 모두 String 직렬화
- 발행: 공통 이벤트 객체를 String으로 직렬화해서 보낸다. 소비: String을 받아 공통 이벤트 객체로 역직렬화한다.
- Producer와 Consumer는 각 도메인의 `infrastructure/messaging`에 둔다.
- 이벤트 클래스는 `common-event`(1.5.0)의 것을 쓰고 프로젝트 안에 복제하지 않는다. 발행·소비 구현은 해당 기능 작업에서 추가하고, 그 전에는 의존성만 둔다. (자세한 내용은 [common-module.md](common-module.md))

## 저장소 역할 (기본안)

| 저장소 | 용도 |
|---|---|
| MySQL (JPA) | 방송 정보, 상태 등 영속 핵심 데이터 |
| Redis | 실시간 시청자 수, 접속 세션 등 휘발성·고빈도 데이터 |
| MongoDB | 채팅 메시지 등 대량 로그성 데이터 |

기본안이다. 이 표에 없는 데이터를 새로 저장하거나 용도를 바꿀 때는 개발자에게 확인한다.

## 영상 (Nginx-RTMP)

- RTMPS 송출 수신과 HLS 재생은 Nginx-RTMP가 담당한다. 로컬 개발용 설정만 이 저장소의 `nginx/`(Dockerfile, nginx.conf)와 `docker-compose-local.yml`에서 관리하며, 로컬은 RTMP(TLS 없음)로 받는다. 이미지는 `auth_request` 모듈을 넣기 위해 nginx + nginx-rtmp-module을 직접 빌드한다.
- Spring Boot는 영상 스트림을 처리하지 않는다. 연동은 아래뿐이며, 그 밖의 연동이 필요하면 개발자에게 방식을 확인한다.
  - 송출 콜백(LIVE-14): Nginx-RTMP `live` application의 `on_publish`·`on_publish_done`이 `POST /internal/v1/stream-callbacks?token={callback-token}`을 호출하고, form의 `call`(`publish`/`publish_done`)로 나눈다. 토큰이 다르면 403이다.
  - 송출 시작(`call=publish`): 송출 키가 있고 라이브가 CREATED·READY·RUNNING·PAUSED면 PAUSED는 RUNNING으로 되돌리고, `302 Location: {relay-url}/{liveUuid}`로 응답한다. Nginx-RTMP는 그 주소(`show` application)로 중계해 HLS를 만든다. Nginx-RTMP는 응답 본문을 읽지 않으므로 이 응답만 `ApiResponse` 대신 리다이렉트로 한다.
  - 송출 종료(`call=publish_done`): RUNNING이면 Redis `live:stream:disconnect-count:{liveUuid}`를 `INCR`하고 PAUSED로 바꾸며, 누적 3번째 끊김이면 TERMINATED(`DISCONNECTED`)로 종료한다. 재접속해도 횟수는 초기화하지 않는다.
  - 송출 유지(`call=update_publish`): `on_update`가 30초(`notify_update_timeout`)마다 호출한다. 송출 연결 기록의 TTL을 늘리고, 종료·취소된 라이브면 409로 응답해 Nginx-RTMP가 송출을 끊게 한다.
  - 송출 연결 여부는 Redis `live:stream:ingest-connected:{liveUuid}`(TTL 90초)에 두고 송출 시작·유지에서 쓰고 송출 종료에서 지운다. `on_publish_done`이 빠져도 90초 뒤 미연결이 된다. 끊김 횟수 키는 TTL 24시간이다.
  - 송출 점검 통과 기록은 `live_streams.ingest_checked_at`에 처음 송출된 시각으로 남긴다. 자동 취소(예정 시작 + 10분)에서 한 번도 송출하지 않은 라이브만 취소하고, 점검을 통과한 라이브는 대기시키는 기준이다.
  - 송출 점검 완료(Redis `live:stream:ingest-checked:{liveUuid}`, TTL 10분)는 송출이 허용되거나 이어질 때(`on_publish`·`on_update`) 쇼핑몰이 정지되지 않은 경우에만 갱신한다. 송출 연결 여부(`ingest-connected`)와 별개다.
  - 방송 시작(`POST /api/v1/seller/lives/{liveId}/start`): CREATED·READY 라이브를 RUNNING으로 바꾼다. 조건은 사전 점검의 `canStart`와 같고, 맞지 않으면 409(`LIVE4091`)다. 막힌 사유는 사전 점검의 `blockedReason`으로 확인한다.
  - 방송 종료(`POST /api/v1/seller/lives/{liveId}/broadcast-terminations`): RUNNING·PAUSED 라이브를 `TERMINATED`(`SELLER_ENDED`)로 바꾸고 종료 정보를 응답한다. 쇼핑몰 관리자만 호출할 수 있고, 방송 중이 아니면 409(`LIVE4091`)다. 종료 후 송출자는 다음 `on_update` 콜백에서 409를 받아 끊긴다(최대 30초). nginx control 모듈로 즉시 끊는 방식은 쓰지 않는다.
  - 준비됨 전환: 1분마다(`LiveReadyScheduler`) 예정 시각이 지난 CREATED 라이브 중 점검 완료 키가 살아 있는 것을 READY로 바꾼다. 상태 전이는 `@Version`으로 한쪽만 성공하게 하고, 충돌한 라이브는 건너뛴다. READY는 방송 대기(`LiveStatus.isWaiting()`)에 포함되며, 방송 시작 전이므로 시청자 재생 대상(RUNNING·PAUSED)은 아니다.
  - 사전 점검(`GET /api/v1/seller/lives/{liveId}/preflight`)은 종료·취소된 라이브면 409(`LIVE40913`)다. `ingestConnected`가 위 Redis 값이다.
  - 상태 전이는 `LiveEntity`의 `@Version`으로 한쪽만 성공시키고, 버전 충돌은 `LIVE4091`(409)로 바꾼다.
  - 판매자 미리보기 주소: `{preview-playback-url}/{liveUuid}.m3u8`. 사전 점검은 방송 시작 전(CREATED)이면 송출 연결과 관계없이 이 주소를 주고, 방송 시작 뒤에는 송출이 연결됐을 때만 준다. 시청자 재생 주소와 같은 HLS 파일을 Nginx HTTP 경로만 나눠 제공한다(`/preview/hls`, `/hls`). `/preview/hls`는 `.m3u8`·`.ts` 요청마다 `auth_request`로 `GET /internal/v1/lives/preview-auth`를 호출해 `X-User-Id`가 라이브 쇼핑몰 관리자인지 확인한다. `auth_request`는 401·403 외의 실패 응답을 500으로 바꾸므로 이 API는 거절을 401·403으로만 한다. 시청자 경로(`/hls`)의 RUNNING 확인은 아직 없다.
  - 재생 주소: `{playback-url}/{liveUuid}.m3u8`. 송출 키가 재생 주소에 드러나지 않게 방송 ID를 쓴다. `on_publish`에 이름만 돌려주는 리다이렉트는 HLS 파일 이름에 반영되지 않아(nginx-rtmp 1.2.2 확인) `rtmp://` 중계를 쓴다.
