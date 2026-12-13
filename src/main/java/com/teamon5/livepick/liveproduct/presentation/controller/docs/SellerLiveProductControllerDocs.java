package com.teamon5.livepick.liveproduct.presentation.controller.docs;

import com.msa.common.auth.AuthUser;
import com.msa.common.web.response.ApiResponse;
import com.teamon5.livepick.liveproduct.presentation.dto.SellerLiveProductAddRequest;
import com.teamon5.livepick.liveproduct.presentation.dto.SellerLiveProductAddResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.UUID;
import org.springframework.http.ResponseEntity;

@Tag(name = "판매자 라이브 상품", description = "판매자 라이브 상품 관리 API")
public interface SellerLiveProductControllerDocs {

  @Operation(summary = "라이브 상품 추가",
      description = "방송 대기 중인 라이브에 상품 옵션을 연결한다. 라이브당 최대 5개까지 연결할 수 있다.")
  @ApiResponses({
      @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "201",
          description = "추가 성공. 이번에 추가한 상품만 응답한다."),
      @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400",
          description = "상품 개수, 요청 안의 중복 옵션 검증 실패"),
      @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403",
          description = "쇼핑몰 관리자가 아님"),
      @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404",
          description = "쇼핑몰의 라이브가 아님"),
      @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409",
          description = "방송 대기 상태가 아님, 5개 초과, 이미 연결된 옵션")
  })
  ResponseEntity<ApiResponse<SellerLiveProductAddResponse>> addProducts(
      @Parameter(description = "쇼핑몰 ID") UUID shopId,
      @Parameter(description = "라이브 ID") UUID liveId,
      @Parameter(hidden = true) AuthUser user,
      SellerLiveProductAddRequest request);

  @Operation(summary = "라이브 상품 삭제",
      description = "방송 대기 중인 라이브에서 상품 옵션 연결을 해제한다. 최소 1개는 남아야 한다.")
  @ApiResponses({
      @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200",
          description = "삭제 성공"),
      @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403",
          description = "쇼핑몰 관리자가 아님"),
      @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404",
          description = "쇼핑몰의 라이브가 아니거나 연결된 상품 옵션이 아님"),
      @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409",
          description = "방송 대기 상태가 아님, 마지막 1개")
  })
  ResponseEntity<ApiResponse<Void>> removeProduct(
      @Parameter(description = "쇼핑몰 ID") UUID shopId,
      @Parameter(description = "라이브 ID") UUID liveId,
      @Parameter(description = "상품 옵션 ID") UUID productOptionId,
      @Parameter(hidden = true) AuthUser user);
}
