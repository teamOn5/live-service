package com.teamon5.livepick.media.presentation.controller.docs;

import com.msa.common.web.response.ApiResponse;
import com.teamon5.livepick.media.presentation.dto.TestMediaImageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.multipart.MultipartFile;

@Tag(name = "테스트 - 미디어", description = "이미지 저장소 연동 확인용 API (운영 제외)")
public interface TestMediaControllerDocs {

  @Operation(summary = "이미지 업로드 확인",
      description = "이미지를 저장소(local: 로컬 폴더, dev: S3)에 올리고 미디어 ID와 URL을 반환한다.")
  @ApiResponses({
      @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "201",
          description = "업로드 성공"),
      @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400",
          description = "이미지 크기(10MB), 형식(image/*) 검증 실패"),
      @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "500",
          description = "저장소 저장 실패")
  })
  ResponseEntity<ApiResponse<List<TestMediaImageResponse>>> uploadImages(
      @Parameter(description = "이미지 파일(각 10MB 이하)") List<MultipartFile> images);
}
