package com.teamon5.livepick.liveproduct.domain.exception;

import com.msa.common.core.error.ErrorCode;
import org.springframework.http.HttpStatus;

public enum LiveProductErrorCode implements ErrorCode {

  DUPLICATE_LIVE_PRODUCT_OPTION("LIVE4004", HttpStatus.BAD_REQUEST,
      "같은 상품 옵션을 중복으로 등록할 수 없습니다.");

  private final String code;
  private final HttpStatus httpStatus;
  private final String message;

  LiveProductErrorCode(String code, HttpStatus httpStatus, String message) {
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
