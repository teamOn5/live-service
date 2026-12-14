package com.teamon5.livepick.livestream.infrastructure.websocket;

import com.msa.common.auth.AuthHeaders;
import com.teamon5.livepick.livestream.domain.enums.ChatSenderRole;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.server.HandshakeInterceptor;

// 게이트웨이가 토큰을 검증해 넣은 X-Account-Id로 사용자를 정한다. 게이트웨이를 거치지 않은 요청은 헤더가 없어 거절된다.
@Component
public class LiveHandshakeInterceptor implements HandshakeInterceptor {

  public static final String USER_ID_ATTRIBUTE = "userId";
  public static final String SENDER_ROLE_ATTRIBUTE = "senderRole";

  @Override
  public boolean beforeHandshake(ServerHttpRequest request, ServerHttpResponse response,
      WebSocketHandler wsHandler, Map<String, Object> attributes) {
    HttpHeaders headers = request.getHeaders();
    UUID userId = parseAccountId(headers);
    if (userId == null) {
      response.setStatusCode(HttpStatus.UNAUTHORIZED);
      return false;
    }
    attributes.put(USER_ID_ATTRIBUTE, userId);
    attributes.put(SENDER_ROLE_ATTRIBUTE, senderRoleOf(headers.getFirst(AuthHeaders.USER_ROLE)));
    return true;
  }

  // 토큰 역할로 채팅 발신자 역할을 정한다. SELLER는 판매자, MANAGER는 관리자이고 나머지는 시청자다.
  static ChatSenderRole senderRoleOf(String role) {
    if ("SELLER".equals(role)) {
      return ChatSenderRole.SELLER;
    }
    if ("MANAGER".equals(role)) {
      return ChatSenderRole.ADMIN;
    }
    return ChatSenderRole.VIEWER;
  }

  @Override
  public void afterHandshake(ServerHttpRequest request, ServerHttpResponse response,
      WebSocketHandler wsHandler, Exception exception) {
  }

  private static UUID parseAccountId(HttpHeaders headers) {
    String accountId = headers.getFirst(AuthHeaders.ACCOUNT_ID);
    if (accountId == null) {
      return null;
    }
    try {
      return UUID.fromString(accountId);
    } catch (IllegalArgumentException exception) {
      return null;
    }
  }
}
