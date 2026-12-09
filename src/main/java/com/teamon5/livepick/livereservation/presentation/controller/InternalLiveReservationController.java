package com.teamon5.livepick.livereservation.presentation.controller;

import com.msa.common.web.response.ApiResponse;
import com.msa.common.web.response.ApiResponses;
import com.teamon5.livepick.livereservation.application.service.LiveReservationQueryService;
import com.teamon5.livepick.livereservation.presentation.controller.docs.InternalLiveReservationControllerDocs;
import com.teamon5.livepick.livereservation.presentation.dto.InternalLiveReservedUsersResponse;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/internal/v1/lives/{liveId}/reservations")
@RequiredArgsConstructor
public class InternalLiveReservationController implements InternalLiveReservationControllerDocs {

  private final LiveReservationQueryService liveReservationQueryService;

  @Override
  @GetMapping
  public ResponseEntity<ApiResponse<InternalLiveReservedUsersResponse>> getReservedUsers(
      @PathVariable UUID liveId) {
    return ApiResponses.ok(new InternalLiveReservedUsersResponse(liveId,
        liveReservationQueryService.findReservedUserIds(liveId)));
  }
}
