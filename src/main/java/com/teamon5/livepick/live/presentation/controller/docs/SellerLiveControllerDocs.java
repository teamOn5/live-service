package com.teamon5.livepick.live.presentation.controller.docs;

import com.msa.common.core.page.PageResult;
import com.msa.common.web.response.ApiResponse;
import com.teamon5.livepick.live.presentation.dto.SellerLiveCreateRequest;
import com.teamon5.livepick.live.presentation.dto.SellerLiveCreateResponse;
import com.teamon5.livepick.live.presentation.dto.SellerLiveItemResponse;
import com.teamon5.livepick.live.presentation.dto.SellerLiveSearchRequest;
import com.teamon5.livepick.live.presentation.dto.SellerLiveStatusCountRequest;
import com.teamon5.livepick.live.presentation.dto.SellerLiveStatusCountResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.UUID;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.http.ResponseEntity;

@Tag(name = "판매자 라이브", description = "판매자 라이브 관리 API")
public interface SellerLiveControllerDocs {

  @Operation(summary = "라이브 생성",
      description = "JSON으로 방송 정보를 받는다. 썸네일(thumbnailMediaId)과 호스트 사진"
          + "(hosts[].profileMediaId)은 업로드 완료 API가 준 mediaId를 보낸다. "
          + "방송 정보와 상품·쿠폰 ID를 저장하고 송출 키를 발급한다. "
          + "송출 키와 송출·재생 주소는 응답하지 않고 송출 사전 점검 API로 조회한다.")
  @ApiResponses({
      @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "201",
          description = "생성 성공"),
      @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400",
          description = "글자 수, 개수, 시간, 중복 ID 등 검증 실패"),
      @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403",
          description = "쇼핑몰 관리자가 아님"),
      @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404",
          description = "존재하지 않는 mediaId"),
      @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409",
          description = "일정 겹침, 예정 라이브 3개 초과, 같은 날 2개 초과, 같은 쇼핑몰의 생성 처리 중")
  })
  ResponseEntity<ApiResponse<SellerLiveCreateResponse>> createLive(
      @Parameter(description = "쇼핑몰 ID") UUID shopId,
      @Parameter(description = "요청한 사용자 ID") UUID userId,
      @Parameter(description = "방송 정보(JSON)") SellerLiveCreateRequest request);

  @Operation(summary = "판매자 라이브 관리 목록 조회",
      description = "쇼핑몰의 라이브 목록을 상태·카테고리·검색어로 조회한다.")
  @ApiResponses({
      @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200",
          description = "조회 성공"),
      @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400",
          description = "잘못된 요청 값")
  })
  ResponseEntity<ApiResponse<PageResult<SellerLiveItemResponse>>> getLives(
      @Parameter(description = "쇼핑몰 ID") UUID shopId,
      @ParameterObject SellerLiveSearchRequest request);

  @Operation(summary = "판매자 라이브 상태별 개수 조회",
      description = "상태 탭에 표시할 개수를 조회한다. 카테고리·검색어는 적용하고 상태는 구분해서 센다.")
  @ApiResponses({
      @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200",
          description = "조회 성공"),
      @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400",
          description = "잘못된 요청 값")
  })
  ResponseEntity<ApiResponse<SellerLiveStatusCountResponse>> getStatusCounts(
      @Parameter(description = "쇼핑몰 ID") UUID shopId,
      @ParameterObject SellerLiveStatusCountRequest request);
}
