package com.teamon5.livepick.live.domain.enums;

import com.teamon5.livepick.live.domain.model.Live;


public enum LiveStatus {
  CREATED,
  READY,
  RUNNING,
  PAUSED,
  TERMINATED,
  CANCELED;

  // 방송 시작 전이면 판매자가 수정·예약·쿠폰 연결을 할 수 있다. 준비됨은 아직 방송 전이다.
  public boolean isWaiting() {
    return this == CREATED || this == READY;
  }

  public boolean isOnAir() {
    return this == RUNNING || this == PAUSED;
  }
}
