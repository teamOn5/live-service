package com.teamon5.livepick.live.domain.enums;

import java.util.List;

public enum LiveStatusFilter {
  LIVE(List.of(LiveStatus.RUNNING, LiveStatus.PAUSED)),
  WAITING(List.of(LiveStatus.CREATED, LiveStatus.READY)),
  ENDED(List.of(LiveStatus.TERMINATED));

  private final List<LiveStatus> statuses;

  LiveStatusFilter(List<LiveStatus> statuses) {
    this.statuses = statuses;
  }

  public List<LiveStatus> statuses() {
    return statuses;
  }
}
