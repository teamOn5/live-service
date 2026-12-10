package com.teamon5.livepick.livestream.presentation.controller;

import com.msa.common.web.response.ApiResponse;
import com.msa.common.web.response.ApiResponses;
import com.teamon5.livepick.livestream.application.service.LiveStreamService;
import com.teamon5.livepick.livestream.presentation.controller.docs.InternalLiveStreamControllerDocs;
import java.net.URI;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/internal/v1")
@RequiredArgsConstructor
public class InternalLiveStreamController implements InternalLiveStreamControllerDocs {

  private final LiveStreamService liveStreamService;

  // Nginx-RTMP on_publish 콜백은 응답 본문을 읽지 않고 상태 코드와 Location만 보므로
  // ApiResponse 대신 302 리다이렉트로 응답한다.
  @Override
  @PostMapping(value = "/stream-callbacks", params = "call=publish",
      consumes = MediaType.APPLICATION_FORM_URLENCODED_VALUE)
  public ResponseEntity<Void> authorizePublish(
      @RequestParam(value = "token", required = false) String token,
      @RequestParam("name") String streamKey) {
    return ResponseEntity.status(HttpStatus.FOUND)
        .location(URI.create(liveStreamService.authorizePublish(token, streamKey)))
        .build();
  }

  @Override
  @PostMapping(value = "/stream-callbacks", params = "call=update_publish",
      consumes = MediaType.APPLICATION_FORM_URLENCODED_VALUE)
  public ResponseEntity<ApiResponse<Void>> keepPublish(
      @RequestParam(value = "token", required = false) String token,
      @RequestParam("name") String streamKey) {
    liveStreamService.keepPublish(token, streamKey);
    return ApiResponses.ok();
  }

  // nginx-rtmp의 on_update는 릴레이 재생 쪽에서 call=update_play로도 30초마다 온다.
  // 이 응답이 실패하면 nginx가 송출을 끊으므로 같은 방식으로 송출 유지 처리한다.
  @PostMapping(value = "/stream-callbacks", params = "call=update_play",
      consumes = MediaType.APPLICATION_FORM_URLENCODED_VALUE)
  public ResponseEntity<ApiResponse<Void>> keepRelayPlaying(
      @RequestParam(value = "token", required = false) String token,
      @RequestParam("name") String streamKey) {
    return keepPublish(token, streamKey);
  }

  @Override
  @PostMapping(value = "/stream-callbacks", params = "call=publish_done",
      consumes = MediaType.APPLICATION_FORM_URLENCODED_VALUE)
  public ResponseEntity<ApiResponse<Void>> endPublish(
      @RequestParam(value = "token", required = false) String token,
      @RequestParam("name") String streamKey) {
    liveStreamService.endPublish(token, streamKey);
    return ApiResponses.ok();
  }

  @Override
  @GetMapping("/lives/preview-auth")
  public ResponseEntity<ApiResponse<Void>> authorizePreview(
      @RequestHeader(value = "X-Original-URI", required = false) String originalUri,
      @RequestHeader(value = "X-User-Id", required = false) UUID userId) {
    liveStreamService.authorizePreview(originalUri, userId);
    return ApiResponses.ok();
  }
}
