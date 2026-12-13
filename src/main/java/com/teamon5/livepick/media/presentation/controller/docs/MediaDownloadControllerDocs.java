package com.teamon5.livepick.media.presentation.controller.docs;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.UUID;
import org.springframework.http.ResponseEntity;

@Tag(name = "미디어 조회", description = "이미지를 S3 주소 노출 없이 보여준다")
public interface MediaDownloadControllerDocs {

  @Operation(summary = "미디어 조회",
      description = "완료된 미디어의 임시 조회 URL(S3 Presigned GET)로 302 리다이렉트한다. "
          + "백엔드는 파일 바이트를 다루지 않는다. 응답은 캐시하지 않는다.")
  @ApiResponses({
      @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "302",
          description = "임시 조회 URL로 이동"),
      @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404",
          description = "미디어가 없거나 업로드가 완료되지 않음")
  })
  ResponseEntity<Void> download(@Parameter(description = "미디어 ID") UUID mediaId);
}
