package com.teamon5.livepick.live.presentation.controller;

import com.msa.common.web.response.ApiResponse;
import com.msa.common.web.response.ApiResponses;
import com.teamon5.livepick.live.application.service.LiveImageQueryService;
import com.teamon5.livepick.live.presentation.controller.docs.TestLiveControllerDocs;
import com.teamon5.livepick.live.presentation.dto.TestLiveImagesResponse;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Profile("!prod")
@RestController
@RequestMapping("/api/v1/test/lives")
@RequiredArgsConstructor
public class TestLiveController implements TestLiveControllerDocs {

  private final LiveImageQueryService liveImageQueryService;

  @Override
  @GetMapping("/{liveId}/images")
  public ResponseEntity<ApiResponse<TestLiveImagesResponse>> getImages(
      @PathVariable UUID liveId) {
    return ApiResponses.ok(TestLiveImagesResponse.from(liveImageQueryService.getImages(liveId)));
  }
}
