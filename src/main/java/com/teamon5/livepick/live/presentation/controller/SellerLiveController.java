package com.teamon5.livepick.live.presentation.controller;

import com.msa.common.core.page.PageResult;
import com.msa.common.web.response.ApiResponse;
import com.msa.common.web.response.ApiResponses;
import com.teamon5.livepick.live.application.facade.LiveCreateFacade;
import com.teamon5.livepick.live.application.service.SellerLiveQueryService;
import com.teamon5.livepick.live.presentation.controller.docs.SellerLiveControllerDocs;
import com.teamon5.livepick.live.presentation.dto.SellerLiveCreateRequest;
import com.teamon5.livepick.live.presentation.dto.SellerLiveCreateResponse;
import com.teamon5.livepick.live.presentation.dto.SellerLiveItemResponse;
import com.teamon5.livepick.live.presentation.dto.SellerLiveSearchRequest;
import com.teamon5.livepick.live.presentation.dto.SellerLiveStatusCountRequest;
import com.teamon5.livepick.live.presentation.dto.SellerLiveStatusCountResponse;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/v1/seller/shops/{shopId}/lives")
@RequiredArgsConstructor
public class SellerLiveController implements SellerLiveControllerDocs {

  private final SellerLiveQueryService sellerLiveQueryService;
  private final LiveCreateFacade liveCreateFacade;

  @Override
  @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
  public ResponseEntity<ApiResponse<SellerLiveCreateResponse>> createLive(
      @PathVariable UUID shopId,
      @RequestHeader("X-User-Id") UUID userId,
      @Valid @RequestPart("request") SellerLiveCreateRequest request,
      @RequestPart("thumbnail") MultipartFile thumbnail,
      @RequestPart(value = "hostProfileImages", required = false)
      List<MultipartFile> hostProfileImages) {
    return ApiResponses.created(SellerLiveCreateResponse.from(liveCreateFacade.create(
        request.toCommand(shopId, userId, thumbnail, hostProfileImages))));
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
  @GetMapping("/status-counts")
  public ResponseEntity<ApiResponse<SellerLiveStatusCountResponse>> getStatusCounts(
      @PathVariable UUID shopId,
      @Valid @ModelAttribute SellerLiveStatusCountRequest request) {
    return ApiResponses.ok(SellerLiveStatusCountResponse.from(
        sellerLiveQueryService.countByStatus(request.toCondition(shopId))));
  }
}
