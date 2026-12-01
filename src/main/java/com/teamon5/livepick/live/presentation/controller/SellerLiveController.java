package com.teamon5.livepick.live.presentation.controller;

import com.msa.common.core.page.PageResult;
import com.msa.common.web.response.ApiResponse;
import com.msa.common.web.response.ApiResponses;
import com.teamon5.livepick.live.application.service.SellerLiveQueryService;
import com.teamon5.livepick.live.presentation.controller.docs.SellerLiveControllerDocs;
import com.teamon5.livepick.live.presentation.dto.SellerLiveItemResponse;
import com.teamon5.livepick.live.presentation.dto.SellerLiveSearchRequest;
import com.teamon5.livepick.live.presentation.dto.SellerLiveStatusCountRequest;
import com.teamon5.livepick.live.presentation.dto.SellerLiveStatusCountResponse;
import jakarta.validation.Valid;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/seller/lives")
@RequiredArgsConstructor
public class SellerLiveController implements SellerLiveControllerDocs {

  private final SellerLiveQueryService sellerLiveQueryService;

  @Override
  @GetMapping
  public ResponseEntity<ApiResponse<PageResult<SellerLiveItemResponse>>> getLives(
      @RequestHeader("X-User-Id") UUID userId,
      @Valid @ModelAttribute SellerLiveSearchRequest request) {
    return ApiResponses.ok(sellerLiveQueryService.search(userId, request.toCondition())
        .map(SellerLiveItemResponse::from));
  }

  @Override
  @GetMapping("/status-counts")
  public ResponseEntity<ApiResponse<SellerLiveStatusCountResponse>> getStatusCounts(
      @RequestHeader("X-User-Id") UUID userId,
      @Valid @ModelAttribute SellerLiveStatusCountRequest request) {
    return ApiResponses.ok(SellerLiveStatusCountResponse.from(
        sellerLiveQueryService.countByStatus(userId, request.toCondition())));
  }
}
