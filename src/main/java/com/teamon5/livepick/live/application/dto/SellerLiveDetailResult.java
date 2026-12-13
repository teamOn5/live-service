package com.teamon5.livepick.live.application.dto;

import com.teamon5.livepick.live.domain.model.LiveReadModel;

public record SellerLiveDetailResult(LiveReadModel live, String previewPlaybackUrl) {}
