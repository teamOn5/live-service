package com.teamon5.livepick.livestream.infrastructure.websocket;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.msa.common.core.error.BusinessException;
import com.msa.common.core.error.CommonErrorCode;
import com.teamon5.livepick.live.application.dto.ShopLiveResult;
import com.teamon5.livepick.live.application.service.LiveQueryService;
import com.teamon5.livepick.live.application.service.ShopPermissionService;
import com.teamon5.livepick.live.domain.enums.LiveStatus;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.MessageBuilder;

class LiveSubscriptionInterceptorTest {

  private final LiveQueryService liveQueryService = mock(LiveQueryService.class);
  private final ShopPermissionService shopPermissionService = mock(ShopPermissionService.class);
  private final LiveSubscriptionInterceptor interceptor =
      new LiveSubscriptionInterceptor(liveQueryService, shopPermissionService);
  private final MessageChannel channel = mock(MessageChannel.class);

  @Test
  void 시청자_토픽_구독은_권한을_확인하지_않는다() {
    UUID liveUuid = UUID.randomUUID();

    interceptor.preSend(subscribe(LiveTopics.viewers(liveUuid), UUID.randomUUID()), channel);

    verify(shopPermissionService, never()).validateWritable(any(), any());
  }

  @Test
  void 판매자_토픽은_쇼핑몰_관리자이면_구독을_허용한다() {
    UUID liveUuid = UUID.randomUUID();
    UUID shopId = UUID.randomUUID();
    UUID userId = UUID.randomUUID();
    when(liveQueryService.getShopLive(liveUuid)).thenReturn(shopLive(liveUuid, shopId));

    Message<?> message = interceptor.preSend(
        subscribe(LiveTopics.seller(liveUuid), userId), channel);

    assertThat(message).isNotNull();
    verify(shopPermissionService).validateWritable(eq(shopId), eq(userId));
  }

  @Test
  void 판매자_토픽은_쇼핑몰_관리자가_아니면_거절한다() {
    UUID liveUuid = UUID.randomUUID();
    UUID shopId = UUID.randomUUID();
    UUID userId = UUID.randomUUID();
    when(liveQueryService.getShopLive(liveUuid)).thenReturn(shopLive(liveUuid, shopId));
    doThrow(new BusinessException(CommonErrorCode.FORBIDDEN))
        .when(shopPermissionService).validateWritable(shopId, userId);

    assertThatThrownBy(() -> interceptor.preSend(
        subscribe(LiveTopics.seller(liveUuid), userId), channel))
        .isInstanceOf(BusinessException.class);
  }

  @Test
  void 판매자_토픽은_세션_사용자가_없으면_거절한다() {
    UUID liveUuid = UUID.randomUUID();

    assertThatThrownBy(() -> interceptor.preSend(
        subscribe(LiveTopics.seller(liveUuid), null), channel))
        .isInstanceOf(BusinessException.class);
    verify(shopPermissionService, never()).validateWritable(any(), any());
  }

  private static Message<byte[]> subscribe(String destination, UUID userId) {
    StompHeaderAccessor accessor = StompHeaderAccessor.create(StompCommand.SUBSCRIBE);
    accessor.setDestination(destination);
    Map<String, Object> sessionAttributes = new HashMap<>();
    if (userId != null) {
      sessionAttributes.put(LiveHandshakeInterceptor.USER_ID_ATTRIBUTE, userId);
    }
    accessor.setSessionAttributes(sessionAttributes);
    return MessageBuilder.createMessage(new byte[0], accessor.getMessageHeaders());
  }

  private static ShopLiveResult shopLive(UUID liveUuid, UUID shopId) {
    return new ShopLiveResult(liveUuid, shopId, LiveStatus.RUNNING,
        LocalDateTime.now(), false);
  }
}
