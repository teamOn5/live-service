package com.teamon5.livepick.livereplay.presentation.controller;

import com.msa.common.web.response.ApiResponse;
import com.msa.common.web.response.ApiResponses;
import com.teamon5.livepick.livereplay.application.dto.LiveReplayResult;
import com.teamon5.livepick.livereplay.application.service.LiveReplayService;
import com.teamon5.livepick.livereplay.presentation.controller.docs.InternalRecordingControllerDocs;
import com.teamon5.livepick.livereplay.presentation.dto.RecordingCallbackResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/internal/v1")
@RequiredArgsConstructor
public class InternalRecordingController implements InternalRecordingControllerDocs {

  private final LiveReplayService liveReplayService;

  @Override
  @PostMapping(value = "/recording-callbacks", params = "call=record_done",
      consumes = MediaType.APPLICATION_FORM_URLENCODED_VALUE)
  public ResponseEntity<ApiResponse<RecordingCallbackResponse>> recordDone(
      @RequestParam(value = "token", required = false) String token,
      @RequestParam("name") String streamKey,
      @RequestParam("path") String recordingPath) {
    LiveReplayResult result = liveReplayService.acceptRecording(token, streamKey, recordingPath);
    return ApiResponses.ok(RecordingCallbackResponse.from(result));
  }
}
