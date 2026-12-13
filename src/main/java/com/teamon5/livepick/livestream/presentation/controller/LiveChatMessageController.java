package com.teamon5.livepick.livestream.presentation.controller;

import com.msa.common.auth.AuthUser;
import com.msa.common.auth.CurrentUser;
import com.msa.common.web.response.ApiResponse;
import com.msa.common.web.response.ApiResponses;
import com.teamon5.livepick.livestream.application.dto.LiveChatReceipt;
import com.teamon5.livepick.livestream.application.dto.LiveChatSendCommand;
import com.teamon5.livepick.livestream.application.service.LiveChatMessageCommandService;
import com.teamon5.livepick.livestream.application.service.LiveChatMessageService;
import com.teamon5.livepick.livestream.presentation.controller.docs.LiveChatMessageControllerDocs;
import com.teamon5.livepick.livestream.presentation.dto.LiveChatHistoryRequest;
import com.teamon5.livepick.livestream.presentation.dto.LiveChatHistoryResponse;
import com.teamon5.livepick.livestream.presentation.dto.LiveChatMessageSendRequest;
import com.teamon5.livepick.livestream.presentation.dto.LiveChatMessageSendResponse;
import jakarta.validation.Valid;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/lives")
@RequiredArgsConstructor
public class LiveChatMessageController implements LiveChatMessageControllerDocs {

  private final LiveChatMessageService liveChatMessageService;
  private final LiveChatMessageCommandService liveChatMessageCommandService;

  @Override
  @GetMapping("/{liveId}/chat-messages")
  public ResponseEntity<ApiResponse<LiveChatHistoryResponse>> getChatMessages(
      @PathVariable UUID liveId,
      @Valid @ModelAttribute LiveChatHistoryRequest request) {
    return ApiResponses.ok(LiveChatHistoryResponse.from(liveChatMessageService.getHistory(
        liveId, request.before(), request.sizeOrDefault())));
  }

  @Override
  @PostMapping("/{liveId}/chat-messages")
  public ResponseEntity<ApiResponse<LiveChatMessageSendResponse>> sendChatMessage(
      @PathVariable UUID liveId,
      @CurrentUser AuthUser user,
      @Valid @RequestBody LiveChatMessageSendRequest request) {
    LiveChatReceipt receipt = liveChatMessageCommandService.send(new LiveChatSendCommand(
        liveId, user.accountId(), request.content()));
    return ApiResponses.created(LiveChatMessageSendResponse.from(receipt));
  }
}
