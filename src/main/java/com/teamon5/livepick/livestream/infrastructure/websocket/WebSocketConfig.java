package com.teamon5.livepick.livestream.infrastructure.websocket;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.messaging.simp.config.ChannelRegistration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;

@Configuration
@EnableWebSocketMessageBroker
@RequiredArgsConstructor
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {

  private final LiveHandshakeInterceptor liveHandshakeInterceptor;
  private final LiveSubscriptionInterceptor liveSubscriptionInterceptor;

  // 서브프로토콜은 STOMP 기본값(v12.stomp 등)을 그대로 쓴다. 직접 지정하면 STOMP 처리기와 협상되지 않아 연결이 끊긴다.
  @Override
  public void registerStompEndpoints(StompEndpointRegistry registry) {
    // 게이트웨이가 Origin을 허용 목록으로 검사한 뒤 들여보내므로, 여기서 출처를 다시 막지 않는다.
    registry.addEndpoint("/ws")
        .setAllowedOriginPatterns("*")
        .addInterceptors(liveHandshakeInterceptor);
  }

  @Override
  public void configureMessageBroker(MessageBrokerRegistry registry) {
    registry.enableSimpleBroker("/topic");
    registry.setApplicationDestinationPrefixes("/app");
  }

  @Override
  public void configureClientInboundChannel(ChannelRegistration registration) {
    registration.interceptors(liveSubscriptionInterceptor);
  }
}
