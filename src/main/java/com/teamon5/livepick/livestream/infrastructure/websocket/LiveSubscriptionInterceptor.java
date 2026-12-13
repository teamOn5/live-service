package com.teamon5.livepick.livestream.infrastructure.websocket;

import com.msa.common.core.error.BusinessException;
import com.msa.common.core.error.CommonErrorCode;
import com.teamon5.livepick.live.application.service.LiveQueryService;
import com.teamon5.livepick.live.application.service.ShopPermissionService;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class LiveSubscriptionInterceptor implements ChannelInterceptor {

  private final LiveQueryService liveQueryService;
  private final ShopPermissionService shopPermissionService;

  @Override
  public Message<?> preSend(Message<?> message, MessageChannel channel) {
    StompHeaderAccessor accessor =
        MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
    if (accessor == null || !StompCommand.SUBSCRIBE.equals(accessor.getCommand())) {
      return message;
    }
    LiveTopics.sellerLiveUuid(accessor.getDestination())
        .ifPresent(liveUuid -> requireSeller(liveUuid, accessor));
    return message;
  }

  // 쇼핑몰 관리자 여부만 보면 되므로 쓰기 권한 검사를 그대로 쓴다.
  private void requireSeller(UUID liveUuid, StompHeaderAccessor accessor) {
    UUID userId = (UUID) accessor.getSessionAttributes()
        .get(LiveHandshakeInterceptor.USER_ID_ATTRIBUTE);
    if (userId == null) {
      throw new BusinessException(CommonErrorCode.UNAUTHORIZED);
    }
    UUID shopId = liveQueryService.getShopLive(liveUuid).shopId();
    shopPermissionService.validateWritable(shopId, userId);
  }
}
