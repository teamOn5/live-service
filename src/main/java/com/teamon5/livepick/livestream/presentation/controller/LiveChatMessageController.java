package com.teamon5.livepick.livestream.presentation.controller;

import com.msa.common.web.response.ApiResponse;
import com.msa.common.web.response.ApiResponses;
import com.teamon5.livepick.livestream.application.service.LiveChatMessageService;
import com.teamon5.livepick.livestream.presentation.controller.docs.LiveChatMessageControllerDocs;
import com.teamon5.livepick.livestream.presentation.dto.LiveChatHistoryRequest;
import com.teamon5.livepick.livestream.presentation.dto.LiveChatHistoryResponse;
import jakarta.validation.Valid;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/lives")
@RequiredArgsConstructor
public class LiveChatMessageController implements LiveChatMessageControllerDocs {

  private final LiveChatMessageService liveChatMessageService;

  @Override
  @GetMapping("/{liveId}/chat-messages")
  public ResponseEntity<ApiResponse<LiveChatHistoryResponse>> getChatMessages(
      @PathVariable UUID liveId,
      @Valid @ModelAttribute LiveChatHistoryRequest request) {
    return ApiResponses.ok(LiveChatHistoryResponse.from(liveChatMessageService.getHistory(
        liveId, request.before(), request.sizeOrDefault())));
  }
}
