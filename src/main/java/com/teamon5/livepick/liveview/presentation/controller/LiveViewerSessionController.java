package com.teamon5.livepick.liveview.presentation.controller;

import com.msa.common.auth.AuthUser;
import com.msa.common.auth.CurrentUser;
import com.msa.common.web.response.ApiResponse;
import com.msa.common.web.response.ApiResponses;
import com.teamon5.livepick.liveview.application.service.LiveViewerSessionService;
import com.teamon5.livepick.liveview.presentation.controller.docs.LiveViewerSessionControllerDocs;
import com.teamon5.livepick.liveview.presentation.dto.ViewerCountResponse;
import com.teamon5.livepick.liveview.presentation.dto.ViewerEnterResponse;
import com.teamon5.livepick.liveview.presentation.dto.ViewerHeartbeatResponse;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/lives/{liveId}/viewer-sessions")
@RequiredArgsConstructor
public class LiveViewerSessionController implements LiveViewerSessionControllerDocs {

  private final LiveViewerSessionService liveViewerSessionService;

  @Override
  @PostMapping
  public ResponseEntity<ApiResponse<ViewerEnterResponse>> enter(
      @CurrentUser(required = false) AuthUser user,
      @RequestHeader("X-Device-Id") String deviceId,
      @PathVariable UUID liveId) {
    return ApiResponses.ok(ViewerEnterResponse.from(
        liveViewerSessionService.enter(liveId, accountIdOf(user), deviceId)));
  }

  @Override
  @PutMapping("/me/heartbeat")
  public ResponseEntity<ApiResponse<ViewerHeartbeatResponse>> heartbeat(
      @CurrentUser(required = false) AuthUser user,
      @RequestHeader("X-Device-Id") String deviceId,
      @PathVariable UUID liveId) {
    return ApiResponses.ok(new ViewerHeartbeatResponse(
        liveViewerSessionService.heartbeat(liveId, accountIdOf(user), deviceId)));
  }

  @Override
  @DeleteMapping("/me")
  public ResponseEntity<Void> leave(
      @CurrentUser(required = false) AuthUser user,
      @RequestHeader("X-Device-Id") String deviceId,
      @PathVariable UUID liveId) {
    liveViewerSessionService.leave(liveId, accountIdOf(user), deviceId);
    return ResponseEntity.noContent().build();
  }

  @Override
  @GetMapping("/count")
  public ResponseEntity<ApiResponse<ViewerCountResponse>> countViewers(
      @PathVariable UUID liveId) {
    return ApiResponses.ok(ViewerCountResponse.from(
        liveViewerSessionService.countViewers(liveId)));
  }

  private UUID accountIdOf(AuthUser user) {
    return user == null ? null : user.accountId();
  }
}
