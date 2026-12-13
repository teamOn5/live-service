package com.teamon5.livepick.livestream.domain.exception;

import com.msa.common.core.error.ErrorCode;
import org.springframework.http.HttpStatus;

public enum LiveStreamErrorCode implements ErrorCode {

  STREAM_KEY_NOT_FOUND("LIVE4042", HttpStatus.NOT_FOUND, "송출 키를 찾을 수 없습니다."),
  CHAT_MESSAGE_NOT_FOUND("LIVE4044", HttpStatus.NOT_FOUND, "채팅 메시지를 찾을 수 없습니다."),
  LIVE_NOT_PUBLISHABLE("LIVE40913", HttpStatus.CONFLICT,
      "방송 대기 중이거나 방송 중인 라이브만 송출할 수 있습니다."),
  CHAT_DISABLED("LIVE4031", HttpStatus.FORBIDDEN, "채팅을 보낼 수 없습니다.");

  private final String code;
  private final HttpStatus httpStatus;
  private final String message;

  LiveStreamErrorCode(String code, HttpStatus httpStatus, String message) {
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
