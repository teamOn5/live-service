package com.teamon5.livepick.livestream.presentation.controller;

import com.msa.common.web.response.ApiResponse;
import com.msa.common.web.response.ApiResponses;
import com.teamon5.livepick.livestream.application.facade.LivePreflightFacade;
import com.teamon5.livepick.livestream.presentation.controller.docs.SellerLiveStreamControllerDocs;
import com.teamon5.livepick.livestream.presentation.dto.SellerLivePreflightResponse;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/seller/lives/{liveId}")
@RequiredArgsConstructor
public class SellerLiveStreamController implements SellerLiveStreamControllerDocs {

  private final LivePreflightFacade livePreflightFacade;

  @Override
  @GetMapping("/preflight")
  public ResponseEntity<ApiResponse<SellerLivePreflightResponse>> getPreflight(
      @PathVariable UUID liveId,
      @RequestHeader("X-User-Id") UUID userId) {
    return ApiResponses.ok(SellerLivePreflightResponse.from(
        livePreflightFacade.get(userId, liveId)));
  }
}
