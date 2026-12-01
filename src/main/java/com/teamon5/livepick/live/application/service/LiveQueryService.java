package com.teamon5.livepick.live.application.service;

import com.teamon5.livepick.live.application.dto.LiveListResult;
import com.teamon5.livepick.live.application.dto.LiveSearchCondition;

public interface LiveQueryService {

  LiveListResult search(LiveSearchCondition condition);
}
