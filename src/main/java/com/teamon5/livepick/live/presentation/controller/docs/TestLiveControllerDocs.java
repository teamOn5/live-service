package com.teamon5.livepick.live.presentation.controller.docs;

import com.msa.common.web.response.ApiResponse;
import com.teamon5.livepick.live.presentation.dto.TestLiveImagesResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.UUID;
import org.springframework.http.ResponseEntity;

@Tag(name = "테스트 - 라이브", description = "라이브 생성 결과 확인용 API (운영 제외)")
public interface TestLiveControllerDocs {

  @Operation(summary = "라이브 이미지 확인",
      description = "라이브 생성 때 올린 썸네일과 호스트 사진의 미디어 ID와 URL을 반환한다.")
  @ApiResponses({
      @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200",
          description = "조회 성공"),
      @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404",
          description = "라이브가 없음")
  })
  ResponseEntity<ApiResponse<TestLiveImagesResponse>> getImages(
      @Parameter(description = "라이브 ID") UUID liveId);
}
