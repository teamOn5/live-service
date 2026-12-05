package com.teamon5.livepick.media.presentation.controller.docs;

import com.msa.common.web.response.ApiResponse;
import com.teamon5.livepick.media.presentation.dto.MediaCompleteResponse;
import com.teamon5.livepick.media.presentation.dto.UploadUrlRequest;
import com.teamon5.livepick.media.presentation.dto.UploadUrlResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.UUID;
import org.springframework.http.ResponseEntity;

@Tag(name = "미디어 업로드", description = "라이브 썸네일 등 이미지를 Presigned URL로 직접 업로드한다")
public interface MediaUploadControllerDocs {

  @Operation(summary = "업로드 URL 발급",
      description = "업로드 발급 정보를 PENDING으로 저장하고 S3 Presigned PUT URL을 반환한다. "
          + "프론트는 requiredHeaders를 붙여 uploadUrl로 파일을 PUT한 뒤 완료 API를 호출한다.")
  @ApiResponses({
      @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "201",
          description = "발급 성공"),
      @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400",
          description = "이미지 크기(10MB) 또는 형식(image/*) 검증 실패"),
      @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "500",
          description = "저장소 오류")
  })
  ResponseEntity<ApiResponse<UploadUrlResponse>> issueUploadUrl(
      @Parameter(description = "로그인 사용자 ID (Gateway가 전달)") UUID userId,
      UploadUrlRequest request);

  @Operation(summary = "업로드 완료",
      description = "S3에 실제 객체가 있는지 확인하고 미디어를 확정한다. 이미 완료된 건은 같은 결과를 반환한다.")
  @ApiResponses({
      @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200",
          description = "완료 성공"),
      @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403",
          description = "발급받은 사용자가 아님"),
      @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404",
          description = "업로드 ID 없음"),
      @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409",
          description = "URL 만료 또는 업로드된 파일 없음"),
      @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400",
          description = "업로드된 파일 크기 또는 형식이 발급 정보와 다름")
  })
  ResponseEntity<ApiResponse<MediaCompleteResponse>> complete(
      @Parameter(description = "로그인 사용자 ID (Gateway가 전달)") UUID userId,
      @Parameter(description = "업로드 발급 ID") UUID uploadId);
}
