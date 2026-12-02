package com.teamon5.livepick.livecoupon.domain.exception;

import com.msa.common.core.error.ErrorCode;
import org.springframework.http.HttpStatus;

public enum LiveCouponErrorCode implements ErrorCode {

  DUPLICATE_LIVE_COUPON("LIVE4000", HttpStatus.BAD_REQUEST, "같은 쿠폰을 중복으로 등록할 수 없습니다.");

  private final String code;
  private final HttpStatus httpStatus;
  private final String message;

  LiveCouponErrorCode(String code, HttpStatus httpStatus, String message) {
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
