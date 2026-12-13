package com.teamon5.livepick.liveview.domain.enums;

public enum OutboxStatus {
  PENDING,
  READY,
  PUBLISHED,
  // 대상이 이미 없어서 이벤트를 보내지 않는 행이다. 릴레이는 읽지 않는다.
  SKIPPED
}
