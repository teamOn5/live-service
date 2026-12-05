package com.teamon5.livepick.live.presentation.dto;

import com.msa.common.core.page.PageResult;
import com.teamon5.livepick.live.application.dto.LiveListResult;
import com.teamon5.livepick.live.domain.enums.LiveStatus;
import java.util.Map;

public record LiveListResponse(
    PageResult<LiveItemResponse> page,
    StatusCountResponse statusCounts) {

  public static LiveListResponse from(LiveListResult result) {
    return new LiveListResponse(result.lives().map(LiveItemResponse::from),
        StatusCountResponse.from(result.statusCounts()));
  }

  public record StatusCountResponse(long all, long live, long waiting, long ended) {

    static StatusCountResponse from(Map<LiveStatus, Long> counts) {
      long live = counts.getOrDefault(LiveStatus.RUNNING, 0L)
          + counts.getOrDefault(LiveStatus.PAUSED, 0L);
      long waiting = counts.getOrDefault(LiveStatus.CREATED, 0L)
          + counts.getOrDefault(LiveStatus.READY, 0L);
      long ended = counts.getOrDefault(LiveStatus.TERMINATED, 0L);
      return new StatusCountResponse(live + waiting + ended, live, waiting, ended);
    }
  }
}
