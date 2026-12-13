package com.teamon5.livepick.livecoupon.presentation.controller;

import com.msa.common.auth.AuthUser;
import com.msa.common.auth.CurrentUser;
import com.msa.common.web.response.ApiResponse;
import com.msa.common.web.response.ApiResponses;
import com.teamon5.livepick.livecoupon.application.service.LiveCouponClaimService;
import com.teamon5.livepick.livecoupon.presentation.controller.docs.LiveCouponClaimControllerDocs;
import com.teamon5.livepick.livecoupon.presentation.dto.LiveCouponClaimRequest;
import com.teamon5.livepick.livecoupon.presentation.dto.LiveCouponClaimResponse;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/lives/{liveId}/coupon-claims")
@RequiredArgsConstructor
public class LiveCouponClaimController implements LiveCouponClaimControllerDocs {

  private final LiveCouponClaimService liveCouponClaimService;

  @Override
  @PostMapping
  public ResponseEntity<ApiResponse<LiveCouponClaimResponse>> claim(
      @CurrentUser AuthUser user,
      @PathVariable UUID liveId,
      @Valid @RequestBody(required = false) LiveCouponClaimRequest request) {
    List<UUID> couponIds = request == null ? null : request.couponIds();
    return ApiResponses.ok(LiveCouponClaimResponse.from(
        liveCouponClaimService.claim(liveId, user.accountId(), couponIds)));
  }
}
