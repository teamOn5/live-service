package com.teamon5.livepick.livecoupon.presentation.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.UUID;

public record LiveCouponClaimRequest(
    @Size(max = 5) List<@NotNull UUID> couponIds) {
}
