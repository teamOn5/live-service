# 공통 모듈 (`com.msa.common.*`)

GitHub Packages(`https://maven.pkg.github.com/teamon5/common-module`)에서 받는다.
사용 전에 실제 클래스와 메서드를 확인하고, 구현을 추측하지 않는다. 소스 jar 위치는 `~/.gradle/caches/modules-2/files-2.1/com.teamon5/`이다.
공통 모듈이 이미 제공하는 기능은 서비스 안에 다시 구현하지 않는다.

## common-core 0.2.1 (`com.msa.common.core`)

- `error`
  - `ErrorCode`: `status()`, `code()`, `message()`
  - `CommonErrorCode`: INVALID_INPUT, NOT_FOUND, CONFLICT, EXTERNAL_SERVICE_ERROR 등 공통 에러
  - `BusinessException(errorCode)`, `(errorCode, detail)`, `(errorCode, cause)`
  - `ErrorCodeValidator.validate(ErrorCode[])`: 코드 형식 `^[A-Z]+\d{3}\d{0,2}$`(순번 0~2자리). 0.2.0까지는 숫자 4자리만 허용했다.
- `page`
  - `PageConstants`: `DEFAULT_PAGE=0`, `DEFAULT_SIZE=20`, `MAX_SIZE=100`
  - `PageResult<T>`: `of(content, page, size, totalElements)`, `map()`
  - `CursorResult<T>`: `of(content, nextCursor)`, `map()`
- `type`: `MediaType`, `ShopRole`, `UserRole`

## common-web 0.1.0 (`com.msa.common.web`)

- `response`
  - `ApiResponse<T>`: `status`, `code`, `message`, `data`, `errors`, `timestamp`
  - `ApiResponses`: `ok(data)`, `ok()`, `created(data)`, `fail(errorCode)`. 반환형은 `ResponseEntity<ApiResponse<T>>`
  - `FieldErrorResponse`, `SuccessCode`(`COMMON2000`, `COMMON2010`)
- `exception.GlobalExceptionHandler`
  - 자동 설정(`CommonWebAutoConfiguration`)으로 등록된다.
  - `BusinessException`, 검증 예외, 타입 불일치, 404, 405, 그 밖의 `Exception`을 처리한다.
  - 같은 예외를 처리하는 `@RestControllerAdvice`를 서비스 안에 만들지 않는다.

## common-monitoring 0.1.2 (`com.msa.common.monitoring`)

EnvironmentPostProcessor가 가장 낮은 우선순위로 아래 기본값을 넣는다. 이 설정들을 `application.yaml`에 다시 작성하지 않는다.

- `management.endpoints.web.exposure.include=health,info,prometheus`
- `management.metrics.tags.application=${spring.application.name}`
- `management.metrics.distribution.percentiles-histogram.http.server.requests=true`
- `eureka.instance.metadata-map[prometheus.scrape|prometheus.path]`
- `eureka.instance.prefer-ip-address=true`

## common-event 1.5.0 (`com.msa.common.event`)

- 의존성: `com.teamon5:common-event:1.5.0` (`build.gradle`)
- 라이브 이벤트 record를 제공한다. 예: `live.LiveCreatedEvent`, `live.LiveEndedEvent`, `live.LiveStartedEvent`, `live.LiveCanceledEvent`, `live.LiveUpdatedEvent`, `live.LiveProduct`
- 이벤트 클래스를 프로젝트 안에 복제하거나 임의로 만들지 않는다. 필요한 이벤트는 common-event의 클래스를 그대로 쓴다.
- 현재는 의존성만 추가되어 있다. 발행(Producer)과 소비(Consumer) 구현은 해당 기능 작업에서 추가한다.
