package com.teamon5.livepick.media.presentation.controller;

import com.msa.common.web.response.ApiResponse;
import com.msa.common.web.response.ApiResponses;
import com.teamon5.livepick.media.application.dto.ImageUpload;
import com.teamon5.livepick.media.application.dto.MediaResult;
import com.teamon5.livepick.media.application.service.MediaCommandService;
import com.teamon5.livepick.media.application.service.MediaQueryService;
import com.teamon5.livepick.media.presentation.controller.docs.TestMediaControllerDocs;
import com.teamon5.livepick.media.presentation.dto.TestMediaImageResponse;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@Profile("!prod")
@RestController
@RequestMapping("/api/v1/test/media")
@RequiredArgsConstructor
public class TestMediaController implements TestMediaControllerDocs {

  private final MediaCommandService mediaCommandService;
  private final MediaQueryService mediaQueryService;

  @Override
  @PostMapping(value = "/images", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
  public ResponseEntity<ApiResponse<List<TestMediaImageResponse>>> uploadImages(
      @RequestPart("images") List<MultipartFile> images) {
    List<Long> ids = mediaCommandService.createImages(images.stream().map(this::toImage).toList());
    Map<Long, MediaResult> media = mediaQueryService.findAllById(ids);
    return ApiResponses.created(ids.stream()
        .map(id -> TestMediaImageResponse.from(media.get(id)))
        .toList());
  }

  private ImageUpload toImage(MultipartFile file) {
    return new ImageUpload(file.getOriginalFilename(), file.getContentType(), file.getSize(),
        file);
  }
}
