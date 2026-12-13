package com.teamon5.livepick.livereservation.presentation.controller;

import com.msa.common.auth.AuthUser;
import com.msa.common.auth.CurrentUser;
import com.msa.common.web.response.ApiResponse;
import com.msa.common.web.response.ApiResponses;
import com.teamon5.livepick.livereservation.application.service.LiveReservationCommandService;
import com.teamon5.livepick.livereservation.presentation.controller.docs.LiveReservationControllerDocs;
import com.teamon5.livepick.livereservation.presentation.dto.LiveReservationResponse;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/lives/{liveId}/reservations")
@RequiredArgsConstructor
public class LiveReservationController implements LiveReservationControllerDocs {

  private final LiveReservationCommandService liveReservationCommandService;

  @Override
  @PostMapping
  public ResponseEntity<ApiResponse<LiveReservationResponse>> reserve(
      @CurrentUser(required = false) AuthUser user,
      @PathVariable UUID liveId) {
    UUID userId = user == null ? null : user.accountId();
    return ApiResponses.created(
        LiveReservationResponse.from(liveReservationCommandService.reserve(liveId, userId)));
  }

  @Override
  @DeleteMapping("/me")
  public ResponseEntity<Void> cancel(
      @CurrentUser(required = false) AuthUser user,
      @PathVariable UUID liveId) {
    UUID userId = user == null ? null : user.accountId();
    liveReservationCommandService.cancel(liveId, userId);
    return ResponseEntity.noContent().build();
  }
}
