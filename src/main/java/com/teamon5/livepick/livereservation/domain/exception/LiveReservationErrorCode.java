package com.teamon5.livepick.livereservation.domain.exception;

import com.msa.common.core.error.ErrorCode;
import org.springframework.http.HttpStatus;

public enum LiveReservationErrorCode implements ErrorCode {

  RESERVATION_NOT_FOUND("LIVE4041", HttpStatus.NOT_FOUND, "예약 내역이 없습니다."),
  ALREADY_RESERVED("LIVE4096", HttpStatus.CONFLICT, "이미 예약한 라이브입니다."),
  RESERVATION_NOT_ALLOWED("LIVE4097", HttpStatus.CONFLICT,
      "방송 대기 중인 라이브만 예약하거나 예약을 취소할 수 있습니다.");

  private final String code;
  private final HttpStatus httpStatus;
  private final String message;

  LiveReservationErrorCode(String code, HttpStatus httpStatus, String message) {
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
