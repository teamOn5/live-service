package com.teamon5.livepick.livecoupon.domain.exception;

import com.msa.common.core.error.ErrorCode;
import org.springframework.http.HttpStatus;

public enum LiveCouponErrorCode implements ErrorCode {

  DUPLICATE_LIVE_COUPON("LIVE4000", HttpStatus.BAD_REQUEST, "같은 쿠폰을 중복으로 등록할 수 없습니다."),
  LIVE_COUPON_LIMIT_EXCEEDED("LIVE4098", HttpStatus.CONFLICT, "쿠폰은 최대 5개까지 연결할 수 있습니다."),
  LIVE_COUPON_UPDATE_IN_PROGRESS("LIVE4099", HttpStatus.CONFLICT,
      "같은 라이브의 쿠폰 변경이 처리 중입니다. 잠시 후 다시 시도해 주세요."),
  LIVE_COUPON_NOT_LINKED("LIVE4044", HttpStatus.NOT_FOUND, "라이브에 연결되지 않은 쿠폰입니다."),
  LIVE_COUPON_NOT_CLAIMABLE("LIVE40010", HttpStatus.BAD_REQUEST,
      "지금은 이 쿠폰을 받을 수 없습니다. 발급 기간을 확인해 주세요."),
  LIVE_COUPON_CLAIM_NOT_ON_AIR("LIVE40910", HttpStatus.CONFLICT,
      "라이브 쿠폰은 방송 중에만 받을 수 있습니다."),
  LIVE_COUPON_CLAIM_REJECTED("LIVE40911", HttpStatus.CONFLICT,
      "쿠폰을 더 이상 받을 수 없습니다. 인당 제한 또는 수량이 소진되었습니다.");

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
