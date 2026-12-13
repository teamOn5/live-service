package com.teamon5.livepick.livecoupon.presentation.controller;

import com.msa.common.auth.AuthUser;
import com.msa.common.auth.CurrentUser;
import com.msa.common.web.response.ApiResponse;
import com.msa.common.web.response.ApiResponses;
import com.teamon5.livepick.livecoupon.application.facade.LiveCouponFacade;
import com.teamon5.livepick.livecoupon.presentation.controller.docs.SellerLiveCouponControllerDocs;
import com.teamon5.livepick.livecoupon.presentation.dto.LiveCouponAddRequest;
import com.teamon5.livepick.livecoupon.presentation.dto.LiveCouponAddResponse;
import jakarta.validation.Valid;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/seller/shops/{shopId}/lives/{liveId}/coupons")
@RequiredArgsConstructor
public class SellerLiveCouponController implements SellerLiveCouponControllerDocs {

  private final LiveCouponFacade liveCouponFacade;

  @Override
  @PostMapping
  public ResponseEntity<ApiResponse<LiveCouponAddResponse>> addCoupons(
      @PathVariable UUID shopId,
      @CurrentUser AuthUser user,
      @PathVariable UUID liveId,
      @Valid @RequestBody LiveCouponAddRequest request) {
    return ApiResponses.created(LiveCouponAddResponse.from(
        liveCouponFacade.add(shopId, user.accountId(), liveId, request.shopCouponUuids())));
  }

  @Override
  @DeleteMapping("/{couponId}")
  public ResponseEntity<ApiResponse<Void>> removeCoupon(
      @PathVariable UUID shopId,
      @CurrentUser AuthUser user,
      @PathVariable UUID liveId,
      @PathVariable UUID couponId) {
    liveCouponFacade.remove(shopId, user.accountId(), liveId, couponId);
    return ApiResponses.ok();
  }
}
