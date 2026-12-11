package com.teamon5.livepick.live.presentation.controller;

import com.msa.common.auth.AuthUser;
import com.msa.common.auth.CurrentUser;
import com.msa.common.core.page.PageResult;
import com.msa.common.web.response.ApiResponse;
import com.msa.common.web.response.ApiResponses;
import com.teamon5.livepick.live.application.facade.LiveCancelFacade;
import com.teamon5.livepick.live.application.facade.LiveCreateFacade;
import com.teamon5.livepick.live.application.facade.LiveUpdateFacade;
import com.teamon5.livepick.live.application.service.SellerLiveQueryService;
import com.teamon5.livepick.live.presentation.controller.docs.SellerLiveControllerDocs;
import com.teamon5.livepick.live.presentation.dto.SellerLiveCreateRequest;
import com.teamon5.livepick.live.presentation.dto.SellerLiveCancelResponse;
import com.teamon5.livepick.live.presentation.dto.SellerLiveCreateResponse;
import com.teamon5.livepick.live.presentation.dto.SellerLiveDetailResponse;
import com.teamon5.livepick.live.presentation.dto.SellerLiveItemResponse;
import com.teamon5.livepick.live.presentation.dto.SellerLiveSearchRequest;
import com.teamon5.livepick.live.presentation.dto.SellerLiveStatusCountRequest;
import com.teamon5.livepick.live.presentation.dto.SellerLiveStatusCountResponse;
import com.teamon5.livepick.live.presentation.dto.SellerLiveUpdateRequest;
import com.teamon5.livepick.live.presentation.dto.SellerLiveUpdateResponse;
import jakarta.validation.Valid;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/seller/shops/{shopId}/lives")
@RequiredArgsConstructor
public class SellerLiveController implements SellerLiveControllerDocs {

  private final SellerLiveQueryService sellerLiveQueryService;
  private final LiveCreateFacade liveCreateFacade;
  private final LiveUpdateFacade liveUpdateFacade;
  private final LiveCancelFacade liveCancelFacade;

  @Override
  @PostMapping
  public ResponseEntity<ApiResponse<SellerLiveCreateResponse>> createLive(
      @PathVariable UUID shopId,
      @CurrentUser AuthUser user,
      @Valid @RequestBody SellerLiveCreateRequest request) {
    return ApiResponses.created(SellerLiveCreateResponse.from(liveCreateFacade.create(
        request.toCommand(shopId, user.accountId()))));
  }

  @Override
  @PatchMapping("/{liveId}")
  public ResponseEntity<ApiResponse<SellerLiveUpdateResponse>> updateLive(
      @PathVariable UUID shopId,
      @PathVariable UUID liveId,
      @CurrentUser AuthUser user,
      @Valid @RequestBody SellerLiveUpdateRequest request) {
    return ApiResponses.ok(SellerLiveUpdateResponse.from(liveUpdateFacade.update(
        request.toCommand(shopId, liveId, user.accountId()))));
  }

  @Override
  @PostMapping("/{liveId}/cancellations")
  public ResponseEntity<ApiResponse<SellerLiveCancelResponse>> cancelLive(
      @PathVariable UUID shopId,
      @PathVariable UUID liveId,
      @CurrentUser AuthUser user) {
    return ApiResponses.ok(SellerLiveCancelResponse.from(
        liveCancelFacade.cancel(shopId, liveId, user.accountId())));
  }

  @Override
  @GetMapping
  public ResponseEntity<ApiResponse<PageResult<SellerLiveItemResponse>>> getLives(
      @PathVariable UUID shopId,
      @Valid @ModelAttribute SellerLiveSearchRequest request) {
    return ApiResponses.ok(sellerLiveQueryService.search(request.toCondition(shopId))
        .map(SellerLiveItemResponse::from));
  }

  @Override
  @GetMapping("/{liveId}")
  public ResponseEntity<ApiResponse<SellerLiveDetailResponse>> getLive(
      @PathVariable UUID shopId,
      @PathVariable UUID liveId) {
    return ApiResponses.ok(SellerLiveDetailResponse.from(
        sellerLiveQueryService.getDetail(shopId, liveId)));
  }

  @Override
  @GetMapping("/status-counts")
  public ResponseEntity<ApiResponse<SellerLiveStatusCountResponse>> getStatusCounts(
      @PathVariable UUID shopId,
      @Valid @ModelAttribute SellerLiveStatusCountRequest request) {
    return ApiResponses.ok(SellerLiveStatusCountResponse.from(
        sellerLiveQueryService.countByStatus(request.toCondition(shopId))));
  }
}
