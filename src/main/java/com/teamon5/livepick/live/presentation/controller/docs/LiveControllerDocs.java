package com.teamon5.livepick.live.presentation.controller.docs;

import com.msa.common.web.response.ApiResponse;
import com.teamon5.livepick.live.presentation.dto.LiveListResponse;
import com.teamon5.livepick.live.presentation.dto.LiveSearchRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.UUID;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.http.ResponseEntity;

@Tag(name = "라이브", description = "시청자 라이브 API")
public interface LiveControllerDocs {

  @Operation(summary = "라이브 목록 조회",
      description = "홈 화면의 라이브 카드 목록과 상태 탭 개수를 조회한다. 비로그인도 조회할 수 있다. "
          + "시작 임박순(SCHEDULED)은 status=WAITING에서만 쓸 수 있다.")
  @ApiResponses({
      @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200",
          description = "조회 성공"),
      @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400",
          description = "잘못된 요청 값 또는 정렬·상태 조합"),
      @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401",
          description = "로그인 없이 예약한 라이브(RESERVED) 조회")
  })
  ResponseEntity<ApiResponse<LiveListResponse>> getLives(
      @Parameter(description = "로그인 사용자 ID (Gateway가 전달, 비로그인이면 없음)") UUID userId,
      @ParameterObject LiveSearchRequest request);
}
