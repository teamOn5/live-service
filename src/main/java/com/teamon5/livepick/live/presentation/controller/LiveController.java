package com.teamon5.livepick.live.presentation.controller;

import com.msa.common.web.response.ApiResponse;
import com.msa.common.web.response.ApiResponses;
import com.teamon5.livepick.live.application.service.LiveCategoryQueryService;
import com.teamon5.livepick.live.application.service.LiveQueryService;
import com.teamon5.livepick.live.presentation.controller.docs.LiveControllerDocs;
import com.teamon5.livepick.live.presentation.dto.LiveCategoryResponse;
import com.teamon5.livepick.live.presentation.dto.LiveDetailResponse;
import com.teamon5.livepick.live.presentation.dto.LiveListResponse;
import com.teamon5.livepick.live.presentation.dto.LiveSearchRequest;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/lives")
@RequiredArgsConstructor
public class LiveController implements LiveControllerDocs {

  private final LiveQueryService liveQueryService;
  private final LiveCategoryQueryService liveCategoryQueryService;

  @Override
  @GetMapping
  public ResponseEntity<ApiResponse<LiveListResponse>> getLives(
      @RequestHeader(value = "X-User-Id", required = false) UUID userId,
      @Valid @ModelAttribute LiveSearchRequest request) {
    return ApiResponses.ok(
        LiveListResponse.from(liveQueryService.search(request.toCondition(userId))));
  }

  @Override
  @GetMapping("/{liveId}")
  public ResponseEntity<ApiResponse<LiveDetailResponse>> getLive(
      @RequestHeader(value = "X-User-Id", required = false) UUID userId,
      @PathVariable UUID liveId) {
    return ApiResponses.ok(LiveDetailResponse.from(liveQueryService.getDetail(liveId, userId)));
  }

  @Override
  @GetMapping("/categories")
  public ResponseEntity<ApiResponse<List<LiveCategoryResponse>>> getCategories() {
    return ApiResponses.ok(liveCategoryQueryService.getCategories().stream()
        .map(LiveCategoryResponse::from)
        .toList());
  }
}
