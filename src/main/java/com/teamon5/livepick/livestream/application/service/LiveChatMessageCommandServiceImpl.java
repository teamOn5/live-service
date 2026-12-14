package com.teamon5.livepick.livestream.application.service;

import com.msa.common.core.error.BusinessException;
import com.teamon5.livepick.live.application.service.LiveQueryService;
import com.teamon5.livepick.live.domain.enums.LiveStatus;
import com.teamon5.livepick.live.domain.exception.LiveErrorCode;
import com.teamon5.livepick.livestream.application.client.LiveChatMessageBuffer;
import com.teamon5.livepick.livestream.application.client.LiveRealtimePublisher;
import com.teamon5.livepick.livestream.application.dto.LiveChatMessageBroadcast;
import com.teamon5.livepick.livestream.application.dto.LiveChatReceipt;
import com.teamon5.livepick.livestream.application.dto.LiveChatSendCommand;
import com.teamon5.livepick.livestream.domain.enums.ChatMessageType;
import com.teamon5.livepick.livestream.domain.enums.ChatSenderRole;
import com.teamon5.livepick.livestream.domain.enums.LiveRealtimeAudience;
import com.teamon5.livepick.livestream.domain.exception.LiveStreamErrorCode;
import com.teamon5.livepick.livestream.domain.model.LiveChatMessage;
import java.time.Instant;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class LiveChatMessageCommandServiceImpl implements LiveChatMessageCommandService {

  private static final String CHAT_MESSAGE_TYPE = "CHAT_MESSAGE";

  private final LiveQueryService liveQueryService;
  private final LiveChatMessageBuffer liveChatMessageBuffer;
  private final LiveRealtimePublisher liveRealtimePublisher;

  // 버퍼(Redis Stream)에 먼저 넣고 나서 발송한다. 버퍼 저장이 실패하면 발송하지 않아 저장되지 않은 메시지가 보이지 않게 한다.
  @Override
  public LiveChatReceipt send(LiveChatSendCommand command) {
    requireOnAir(command.liveUuid());
    requireChatEnabled(command.liveUuid());
    LiveChatReceipt receipt = new LiveChatReceipt(UUID.randomUUID(), Instant.now());
    LiveChatMessage message = toMessage(command, receipt);
    liveChatMessageBuffer.append(message);
    liveRealtimePublisher.publish(command.liveUuid(), LiveRealtimeAudience.VIEWERS,
        CHAT_MESSAGE_TYPE, LiveChatMessageBroadcast.from(message));
    return receipt;
  }

  private void requireOnAir(UUID liveUuid) {
    LiveStatus status = liveQueryService.getStatus(liveUuid);
    if (!status.isOnAir()) {
      throw new BusinessException(LiveErrorCode.INVALID_LIVE_STATUS_TRANSITION);
    }
  }

  private void requireChatEnabled(UUID liveUuid) {
    if (!liveQueryService.isChatEnabled(liveUuid)) {
      throw new BusinessException(LiveStreamErrorCode.CHAT_DISABLED);
    }
  }

  // 발신자 닉네임과 프로필 이미지는 아직 가져올 곳이 없어 비워 두고, 역할은 일반 시청자로만 저장한다.
  private static LiveChatMessage toMessage(LiveChatSendCommand command, LiveChatReceipt receipt) {
    return new LiveChatMessage(receipt.messageId(), null,
        command.liveUuid(), ChatMessageType.TEXT,
        new LiveChatMessage.Sender(command.userId(), null, null, ChatSenderRole.VIEWER),
        command.content(), receipt.createdAt(), false);
  }
}
