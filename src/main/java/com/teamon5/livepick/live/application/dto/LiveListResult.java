package com.teamon5.livepick.live.application.dto;

import com.msa.common.core.page.PageResult;
import com.teamon5.livepick.live.domain.enums.LiveStatus;
import java.util.Map;

public record LiveListResult(PageResult<LiveSummary> lives, Map<LiveStatus, Long> statusCounts) {}
