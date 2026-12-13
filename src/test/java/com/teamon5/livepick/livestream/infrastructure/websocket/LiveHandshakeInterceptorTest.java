package com.teamon5.livepick.livestream.infrastructure.websocket;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.msa.common.auth.AuthHeaders;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.web.socket.WebSocketHandler;

class LiveHandshakeInterceptorTest {

  private final LiveHandshakeInterceptor interceptor = new LiveHandshakeInterceptor();

  @Test
  void 계정_헤더가_없으면_핸드셰이크를_401로_거절한다() {
    ServerHttpRequest request = requestWithHeaders(new HttpHeaders());
    ServerHttpResponse response = mock(ServerHttpResponse.class);
    Map<String, Object> attributes = new HashMap<>();

    boolean accepted = interceptor.beforeHandshake(
        request, response, mock(WebSocketHandler.class), attributes);

    assertThat(accepted).isFalse();
    verify(response).setStatusCode(HttpStatus.UNAUTHORIZED);
    assertThat(attributes).doesNotContainKey(LiveHandshakeInterceptor.USER_ID_ATTRIBUTE);
  }

  @Test
  void 계정_헤더가_UUID가_아니면_핸드셰이크를_거절한다() {
    HttpHeaders headers = new HttpHeaders();
    headers.set(AuthHeaders.ACCOUNT_ID, "not-a-uuid");
    ServerHttpResponse response = mock(ServerHttpResponse.class);

    boolean accepted = interceptor.beforeHandshake(
        requestWithHeaders(headers), response, mock(WebSocketHandler.class), new HashMap<>());

    assertThat(accepted).isFalse();
    verify(response).setStatusCode(HttpStatus.UNAUTHORIZED);
  }

  @Test
  void 계정_헤더가_있으면_사용자_ID를_세션_속성에_저장한다() {
    UUID userId = UUID.randomUUID();
    HttpHeaders headers = new HttpHeaders();
    headers.set(AuthHeaders.ACCOUNT_ID, userId.toString());
    Map<String, Object> attributes = new HashMap<>();

    boolean accepted = interceptor.beforeHandshake(requestWithHeaders(headers),
        mock(ServerHttpResponse.class), mock(WebSocketHandler.class), attributes);

    assertThat(accepted).isTrue();
    assertThat(attributes).containsEntry(LiveHandshakeInterceptor.USER_ID_ATTRIBUTE, userId);
  }

  private static ServerHttpRequest requestWithHeaders(HttpHeaders headers) {
    ServerHttpRequest request = mock(ServerHttpRequest.class);
    when(request.getHeaders()).thenReturn(headers);
    return request;
  }
}
