package com.teamon5.livepick.livestream.infrastructure.websocket;

import java.nio.charset.StandardCharsets;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.connection.Message;
import org.springframework.data.redis.connection.MessageListener;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class LiveRealtimeRelay implements MessageListener {

  private final SimpMessagingTemplate messagingTemplate;

  // 모든 인스턴스가 같은 채널을 받아 각자 연결된 클라이언트에게만 전달한다.
  @Override
  public void onMessage(Message message, byte[] pattern) {
    String destination = new String(message.getChannel(), StandardCharsets.UTF_8);
    String body = new String(message.getBody(), StandardCharsets.UTF_8);
    messagingTemplate.convertAndSend(destination, body);
  }
}
