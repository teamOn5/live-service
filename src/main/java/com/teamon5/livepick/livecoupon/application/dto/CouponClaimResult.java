package com.teamon5.livepick.livecoupon.application.dto;

import com.teamon5.livepick.livecoupon.domain.enums.ClaimStatus;
import java.util.UUID;

public record CouponClaimResult(UUID shopCouponUuid, ClaimStatus status) {
}
