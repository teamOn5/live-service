package com.teamon5.livepick.live.domain.exception;

import com.msa.common.core.error.ErrorCode;
import org.springframework.http.HttpStatus;

public enum LiveErrorCode implements ErrorCode {

  INVALID_LIVE_TITLE("LIVE4001", HttpStatus.BAD_REQUEST, "방송 제목은 1자 이상 20자 이하여야 합니다."),
  INVALID_LIVE_DESCRIPTION("LIVE4002", HttpStatus.BAD_REQUEST, "방송 설명은 100자 이하여야 합니다."),
  INVALID_LIVE_SCHEDULE("LIVE4003", HttpStatus.BAD_REQUEST,
      "예정 시작 시각은 현재 이후여야 하고, 예정 종료 시각은 시작 후 10분 이상이어야 합니다."),
  INVALID_HASHTAG("LIVE4005", HttpStatus.BAD_REQUEST, "해시태그는 1자 이상 10자 이하여야 합니다."),
  INVALID_HOST_NAME("LIVE4006", HttpStatus.BAD_REQUEST, "호스트 이름은 1자 이상 10자 이하여야 합니다."),
  INVALID_NOTICE_CONTENT("LIVE4007", HttpStatus.BAD_REQUEST, "공지는 1자 이상 50자 이하여야 합니다."),
  SCHEDULED_SORT_REQUIRES_WAITING("LIVE4008", HttpStatus.BAD_REQUEST,
      "시작 임박순은 방송 대기 중인 라이브에서만 쓸 수 있습니다."),
  ITEM_LIMIT_EXCEEDED("LIVE4009", HttpStatus.BAD_REQUEST, "등록할 수 있는 개수를 초과했습니다."),
  LIVE_NOT_FOUND("LIVE4040", HttpStatus.NOT_FOUND, "라이브를 찾을 수 없습니다."),
  DUPLICATE_LIVE_ITEM("LIVE4090", HttpStatus.CONFLICT, "이미 등록된 항목입니다."),
  INVALID_LIVE_STATUS_TRANSITION("LIVE4091", HttpStatus.CONFLICT,
      "현재 방송 상태에서는 요청한 작업을 할 수 없습니다."),
  LIVE_SCHEDULE_OVERLAPPED("LIVE4092", HttpStatus.CONFLICT, "같은 시간대에 예정된 라이브가 있습니다."),
  SCHEDULED_LIVE_LIMIT_EXCEEDED("LIVE4093", HttpStatus.CONFLICT,
      "예정된 라이브는 최대 3개까지 만들 수 있습니다."),
  DAILY_LIVE_LIMIT_EXCEEDED("LIVE4094", HttpStatus.CONFLICT,
      "같은 날 라이브는 최대 2개까지 만들 수 있습니다."),
  LIVE_CREATE_IN_PROGRESS("LIVE4095", HttpStatus.CONFLICT,
      "같은 쇼핑몰의 라이브 생성이 처리 중입니다. 잠시 후 다시 시도해 주세요."),
  LIVE_VERSION_CONFLICT("LIVE40914", HttpStatus.CONFLICT,
      "라이브 정보가 다른 요청에서 먼저 수정되었습니다. 다시 조회한 뒤 시도해 주세요."),
  CHAT_SETTING_NOT_ALLOWED("LIVE40915", HttpStatus.CONFLICT,
      "현재 방송 상태에서는 채팅 설정을 바꿀 수 없습니다.");

  private final String code;
  private final HttpStatus httpStatus;
  private final String message;

  LiveErrorCode(String code, HttpStatus httpStatus, String message) {
    this.code = code;
    this.httpStatus = httpStatus;
    this.message = message;
  }

  @Override
  public HttpStatus status() {
    return httpStatus;
  }

  @Override
  public String code() {
    return code;
  }

  @Override
  public String message() {
    return message;
  }
}
