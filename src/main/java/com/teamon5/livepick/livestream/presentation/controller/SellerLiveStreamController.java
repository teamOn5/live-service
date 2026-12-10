package com.teamon5.livepick.livestream.presentation.controller;

import com.msa.common.auth.AuthUser;
import com.msa.common.auth.CurrentUser;
import com.msa.common.web.response.ApiResponse;
import com.msa.common.web.response.ApiResponses;
import com.teamon5.livepick.livestream.application.facade.LiveEndFacade;
import com.teamon5.livepick.livestream.application.facade.LivePreflightFacade;
import com.teamon5.livepick.livestream.application.facade.LiveStartFacade;
import com.teamon5.livepick.livestream.presentation.controller.docs.SellerLiveStreamControllerDocs;
import com.teamon5.livepick.livestream.presentation.dto.SellerLiveEndResponse;
import com.teamon5.livepick.livestream.presentation.dto.SellerLivePreflightResponse;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/seller/lives/{liveId}")
@RequiredArgsConstructor
public class SellerLiveStreamController implements SellerLiveStreamControllerDocs {

  private final LivePreflightFacade livePreflightFacade;
  private final LiveStartFacade liveStartFacade;
  private final LiveEndFacade liveEndFacade;

  @Override
  @GetMapping("/preflight")
  public ResponseEntity<ApiResponse<SellerLivePreflightResponse>> getPreflight(
      @PathVariable UUID liveId,
      @CurrentUser AuthUser user) {
    return ApiResponses.ok(SellerLivePreflightResponse.from(
        livePreflightFacade.get(user.accountId(), liveId)));
  }

  @Override
  @PostMapping("/start")
  public ResponseEntity<ApiResponse<Void>> startLive(
      @PathVariable UUID liveId,
      @CurrentUser AuthUser user) {
    liveStartFacade.start(user.accountId(), liveId);
    return ApiResponses.ok();
  }

  @Override
  @PostMapping("/broadcast-terminations")
  public ResponseEntity<ApiResponse<SellerLiveEndResponse>> endLive(
      @PathVariable UUID liveId,
      @CurrentUser AuthUser user) {
    return ApiResponses.ok(SellerLiveEndResponse.from(liveEndFacade.end(user.accountId(), liveId)));
  }
}
