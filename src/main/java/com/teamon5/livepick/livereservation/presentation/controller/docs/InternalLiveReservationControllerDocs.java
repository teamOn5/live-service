package com.teamon5.livepick.livereservation.presentation.controller.docs;

import com.msa.common.web.response.ApiResponse;
import com.teamon5.livepick.livereservation.presentation.dto.InternalLiveReservedUsersResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.UUID;
import org.springframework.http.ResponseEntity;

@Tag(name = "내부 라이브 예약", description = "서비스 간 호출용 라이브 예약 API")
public interface InternalLiveReservationControllerDocs {

  @Operation(summary = "라이브 예약자 목록 조회",
      description = "라이브를 예약한 사용자 ID 목록을 반환한다. 알림 서비스가 취소 이벤트를 받은 뒤 호출한다. "
          + "라이브가 없어도 404 없이 빈 목록을 반환한다.")
  @ApiResponses({
      @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200",
          description = "조회 성공")
  })
  ResponseEntity<ApiResponse<InternalLiveReservedUsersResponse>> getReservedUsers(
      @Parameter(description = "라이브 ID") UUID liveId);
}
