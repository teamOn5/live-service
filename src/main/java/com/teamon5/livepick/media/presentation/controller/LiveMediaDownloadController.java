package com.teamon5.livepick.media.presentation.controller;

import com.teamon5.livepick.media.application.service.MediaQueryService;
import com.teamon5.livepick.media.presentation.controller.docs.MediaDownloadControllerDocs;
import java.net.URI;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/lives/media")
@RequiredArgsConstructor
public class LiveMediaDownloadController implements MediaDownloadControllerDocs {

  private final MediaQueryService mediaQueryService;

  @Override
  @GetMapping("/{mediaId}")
  public ResponseEntity<Void> download(@PathVariable UUID mediaId) {
    String url = mediaQueryService.findDownloadUrl(mediaId);
    return ResponseEntity.status(HttpStatus.FOUND)
        .location(URI.create(url))
        .cacheControl(CacheControl.noStore())
        .build();
  }
}
