package com.teamon5.livepick.media.presentation.controller;

import com.msa.common.web.response.ApiResponse;
import com.msa.common.web.response.ApiResponses;
import com.teamon5.livepick.media.application.service.MediaUploadCommandService;
import com.teamon5.livepick.media.presentation.controller.docs.MediaUploadControllerDocs;
import com.teamon5.livepick.media.presentation.dto.MediaCompleteResponse;
import com.teamon5.livepick.media.presentation.dto.UploadUrlRequest;
import com.teamon5.livepick.media.presentation.dto.UploadUrlResponse;
import jakarta.validation.Valid;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/media")
@RequiredArgsConstructor
public class MediaUploadController implements MediaUploadControllerDocs {

  private final MediaUploadCommandService mediaUploadCommandService;

  @Override
  @PostMapping("/upload-url")
  public ResponseEntity<ApiResponse<UploadUrlResponse>> issueUploadUrl(
      @RequestHeader("X-User-Id") UUID userId,
      @Valid @RequestBody UploadUrlRequest request) {
    return ApiResponses.created(UploadUrlResponse.from(
        mediaUploadCommandService.issueUploadUrl(userId, request.toCommand())));
  }

  @Override
  @PostMapping("/{uploadId}/complete")
  public ResponseEntity<ApiResponse<MediaCompleteResponse>> complete(
      @RequestHeader("X-User-Id") UUID userId,
      @PathVariable UUID uploadId) {
    return ApiResponses.ok(MediaCompleteResponse.from(
        mediaUploadCommandService.complete(userId, uploadId)));
  }
}
