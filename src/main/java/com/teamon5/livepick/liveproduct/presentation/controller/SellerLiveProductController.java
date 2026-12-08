package com.teamon5.livepick.liveproduct.presentation.controller;

import com.msa.common.web.response.ApiResponse;
import com.msa.common.web.response.ApiResponses;
import com.teamon5.livepick.liveproduct.application.facade.LiveProductFacade;
import com.teamon5.livepick.liveproduct.presentation.controller.docs.SellerLiveProductControllerDocs;
import com.teamon5.livepick.liveproduct.presentation.dto.SellerLiveProductAddRequest;
import com.teamon5.livepick.liveproduct.presentation.dto.SellerLiveProductAddResponse;
import jakarta.validation.Valid;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/seller/shops/{shopId}/lives/{liveId}/products")
@RequiredArgsConstructor
public class SellerLiveProductController implements SellerLiveProductControllerDocs {

  private final LiveProductFacade liveProductFacade;

  @Override
  @PostMapping
  public ResponseEntity<ApiResponse<SellerLiveProductAddResponse>> addProducts(
      @PathVariable UUID shopId,
      @PathVariable UUID liveId,
      @RequestHeader("X-User-Id") UUID userId,
      @Valid @RequestBody SellerLiveProductAddRequest request) {
    return ApiResponses.created(SellerLiveProductAddResponse.from(
        liveProductFacade.add(shopId, userId, liveId, request.toCommands())));
  }

  @Override
  @DeleteMapping("/{productOptionId}")
  public ResponseEntity<ApiResponse<Void>> removeProduct(
      @PathVariable UUID shopId,
      @PathVariable UUID liveId,
      @PathVariable UUID productOptionId,
      @RequestHeader("X-User-Id") UUID userId) {
    liveProductFacade.remove(shopId, userId, liveId, productOptionId);
    return ApiResponses.ok();
  }
}
