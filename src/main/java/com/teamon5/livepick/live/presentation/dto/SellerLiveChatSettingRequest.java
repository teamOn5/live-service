package com.teamon5.livepick.live.presentation.dto;

import jakarta.validation.constraints.NotNull;

public record SellerLiveChatSettingRequest(@NotNull Boolean chatEnabled) {
}
