package com.teamon5.livepick.live.presentation.controller.docs;

import com.msa.common.core.page.PageResult;
import com.msa.common.web.response.ApiResponse;
import com.teamon5.livepick.live.presentation.dto.SellerLiveItemResponse;
import com.teamon5.livepick.live.presentation.dto.SellerLiveSearchRequest;
import com.teamon5.livepick.live.presentation.dto.SellerLiveStatusCountRequest;
import com.teamon5.livepick.live.presentation.dto.SellerLiveStatusCountResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.UUID;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.http.ResponseEntity;

@Tag(name = "판매자 라이브", description = "판매자 라이브 관리 API")
public interface SellerLiveControllerDocs {

  @Operation(summary = "판매자 라이브 관리 목록 조회",
      description = "쇼핑몰의 라이브 목록을 상태·카테고리·검색어로 조회한다.")
  @ApiResponses({
      @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200",
          description = "조회 성공"),
      @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400",
          description = "잘못된 요청 값"),
      @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403",
          description = "쇼핑몰 관리자가 아님 (LIVE4030)"),
      @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "502",
          description = "shop-service 호출 실패")
  })
  ResponseEntity<ApiResponse<PageResult<SellerLiveItemResponse>>> getLives(
      @Parameter(in = ParameterIn.HEADER, name = "X-User-Id", required = true,
          description = "Gateway가 전달하는 사용자 ID") UUID userId,
      @ParameterObject SellerLiveSearchRequest request);

  @Operation(summary = "판매자 라이브 상태별 개수 조회",
      description = "상태 탭에 표시할 개수를 조회한다. 카테고리·검색어는 적용하고 상태는 구분해서 센다.")
  @ApiResponses({
      @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200",
          description = "조회 성공"),
      @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400",
          description = "잘못된 요청 값"),
      @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403",
          description = "쇼핑몰 관리자가 아님 (LIVE4030)"),
      @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "502",
          description = "shop-service 호출 실패")
  })
  ResponseEntity<ApiResponse<SellerLiveStatusCountResponse>> getStatusCounts(
      @Parameter(in = ParameterIn.HEADER, name = "X-User-Id", required = true,
          description = "Gateway가 전달하는 사용자 ID") UUID userId,
      @ParameterObject SellerLiveStatusCountRequest request);
}
