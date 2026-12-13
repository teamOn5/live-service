package com.teamon5.livepick.livestream.infrastructure.websocket;

import com.msa.common.auth.AuthHeaders;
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

  static final String USER_ID_ATTRIBUTE = "userId";

  @Override
  public boolean beforeHandshake(ServerHttpRequest request, ServerHttpResponse response,
      WebSocketHandler wsHandler, Map<String, Object> attributes) {
    UUID userId = parseAccountId(request.getHeaders());
    if (userId == null) {
      response.setStatusCode(HttpStatus.UNAUTHORIZED);
      return false;
    }
    attributes.put(USER_ID_ATTRIBUTE, userId);
    return true;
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
