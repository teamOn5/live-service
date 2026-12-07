package com.teamon5.livepick.media.presentation.controller;

import com.msa.common.web.response.ApiResponse;
import com.msa.common.web.response.ApiResponses;
import com.teamon5.livepick.media.application.service.MediaQueryService;
import com.teamon5.livepick.media.presentation.dto.TestDownloadUrlResponse;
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
@RequestMapping("/api/v1/test/media")
@RequiredArgsConstructor
public class TestMediaController {

  private final MediaQueryService mediaQueryService;

  @GetMapping("/{mediaId}/download-url")
  public ResponseEntity<ApiResponse<TestDownloadUrlResponse>> downloadUrl(
      @PathVariable UUID mediaId) {
    return ApiResponses.ok(new TestDownloadUrlResponse(mediaQueryService.findDownloadUrl(mediaId)));
  }
}
