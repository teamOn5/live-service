package com.teamon5.livepick.live.presentation.controller.docs;

import com.msa.common.auth.AuthUser;
import com.msa.common.core.page.PageResult;
import com.msa.common.web.response.ApiResponse;
import com.teamon5.livepick.live.presentation.dto.SellerLiveCancelResponse;
import com.teamon5.livepick.live.presentation.dto.SellerLiveCreateRequest;
import com.teamon5.livepick.live.presentation.dto.SellerLiveCreateResponse;
import com.teamon5.livepick.live.presentation.dto.SellerLiveDetailResponse;
import com.teamon5.livepick.live.presentation.dto.SellerLiveItemResponse;
import com.teamon5.livepick.live.presentation.dto.SellerLiveSearchRequest;
import com.teamon5.livepick.live.presentation.dto.SellerLiveStatusCountRequest;
import com.teamon5.livepick.live.presentation.dto.SellerLiveStatusCountResponse;
import com.teamon5.livepick.live.presentation.dto.SellerLiveUpdateRequest;
import com.teamon5.livepick.live.presentation.dto.SellerLiveUpdateResponse;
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
      @Parameter(hidden = true) AuthUser user,
      @Parameter(description = "방송 정보(JSON)") SellerLiveCreateRequest request);

  @Operation(summary = "라이브 정보 수정",
      description = "방송 대기(CREATED) 라이브의 정보를 수정한다. 보낸 값만 바뀌고, 해시태그와 호스트는 "
          + "보내면 전체를 교체한다. 썸네일과 호스트 사진은 업로드 완료 API가 준 mediaId를 보낸다. "
          + "마지막으로 조회한 version을 보내 동시 수정을 막는다. 예정 시각 변경은 별도 처리한다.")
  @ApiResponses({
      @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200",
          description = "수정 성공"),
      @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400",
          description = "글자 수, 개수 등 검증 실패"),
      @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403",
          description = "쇼핑몰 관리자가 아님"),
      @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404",
          description = "라이브가 없거나 이 쇼핑몰의 라이브가 아님, 존재하지 않는 mediaId"),
      @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409",
          description = "방송 대기 중이 아님(LIVE4091), 버전 불일치(LIVE40914)")
  })
  ResponseEntity<ApiResponse<SellerLiveUpdateResponse>> updateLive(
      @Parameter(description = "쇼핑몰 ID") UUID shopId,
      @Parameter(description = "라이브 ID") UUID liveId,
      @Parameter(hidden = true) AuthUser user,
      @Parameter(description = "수정할 라이브 정보(JSON)") SellerLiveUpdateRequest request);

  @Operation(summary = "라이브 취소",
      description = "방송 대기(CREATED·READY) 라이브를 취소한다. 취소 사유는 판매자 취소로 기록하고 "
          + "요청 본문은 받지 않는다. 예약한 회원에게 알리는 기능은 별도 작업에서 추가한다.")
  @ApiResponses({
      @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200",
          description = "취소 성공"),
      @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403",
          description = "쇼핑몰 관리자가 아님"),
      @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404",
          description = "라이브가 없거나 이 쇼핑몰의 라이브가 아님"),
      @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409",
          description = "방송 대기 중이 아님(LIVE4091), 동시에 다른 전이가 먼저 저장됨(LIVE4091)")
  })
  ResponseEntity<ApiResponse<SellerLiveCancelResponse>> cancelLive(
      @Parameter(description = "쇼핑몰 ID") UUID shopId,
      @Parameter(description = "라이브 ID") UUID liveId,
      @Parameter(hidden = true) AuthUser user);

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

  @Operation(summary = "판매자 라이브 상세 조회",
      description = "수정 화면과 방송 관리 화면에 쓰는 라이브 상세를 조회한다. 취소된 라이브도 전체 정보를 "
          + "응답한다. 미리보기 주소(previewPlaybackUrl)는 방송 대기 중이면 항상, 방송 중·종료 후에는 "
          + "송출이 연결된 때만 응답한다.")
  @ApiResponses({
      @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200",
          description = "조회 성공"),
      @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400",
          description = "liveId 형식 오류"),
      @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404",
          description = "라이브가 없거나 이 쇼핑몰의 라이브가 아님")
  })
  ResponseEntity<ApiResponse<SellerLiveDetailResponse>> getLive(
      @Parameter(description = "쇼핑몰 ID") UUID shopId,
      @Parameter(description = "라이브 ID") UUID liveId);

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
