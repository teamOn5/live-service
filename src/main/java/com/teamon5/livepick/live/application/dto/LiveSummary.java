package com.teamon5.livepick.live.application.dto;

import com.teamon5.livepick.live.domain.model.LiveReadModel;

public record LiveSummary(LiveReadModel live, Long viewerCount, boolean reserved) {}
