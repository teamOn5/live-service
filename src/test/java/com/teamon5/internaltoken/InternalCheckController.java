package com.teamon5.internaltoken;

import com.msa.common.web.response.ApiResponse;
import com.msa.common.web.response.ApiResponses;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
class InternalCheckController {

  @PostMapping("/internal-check/ping")
  ResponseEntity<ApiResponse<InternalPingResponse>> ping(@RequestBody InternalPingRequest request) {
    return ApiResponses.ok(new InternalPingResponse(request.message()));
  }
}
