package com.teamon5.livepick.liveproduct.domain.exception;

import com.msa.common.core.error.ErrorCode;
import org.springframework.http.HttpStatus;

public enum LiveProductErrorCode implements ErrorCode {

  DUPLICATE_LIVE_PRODUCT_OPTION("LIVE4004", HttpStatus.BAD_REQUEST,
      "같은 상품 옵션을 중복으로 등록할 수 없습니다."),
  LIVE_PRODUCT_NOT_FOUND("LIVE4043", HttpStatus.NOT_FOUND, "연결된 상품을 찾을 수 없습니다."),
  LIVE_PRODUCT_LIMIT_EXCEEDED("LIVE40910", HttpStatus.CONFLICT, "상품은 최대 5개까지 연결할 수 있습니다."),
  LAST_LIVE_PRODUCT("LIVE40911", HttpStatus.CONFLICT, "상품은 최소 1개 이상 연결해야 합니다."),
  LIVE_PRODUCT_UPDATE_IN_PROGRESS("LIVE40912", HttpStatus.CONFLICT,
      "같은 라이브의 상품 변경이 처리 중입니다. 잠시 후 다시 시도해 주세요.");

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
