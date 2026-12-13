package com.teamon5.livepick.livestream.infrastructure.websocket;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;

import com.msa.common.core.error.BusinessException;
import com.msa.common.core.error.CommonErrorCode;
import com.teamon5.livepick.live.application.dto.ShopLiveResult;
import com.teamon5.livepick.live.application.service.LiveQueryService;
import com.teamon5.livepick.live.application.service.ShopPermissionService;
import com.teamon5.livepick.live.domain.enums.LiveStatus;
import com.teamon5.livepick.livestream.application.client.LiveRealtimePublisher;
import com.teamon5.livepick.livestream.domain.enums.LiveRealtimeAudience;
import java.lang.reflect.Type;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.messaging.converter.StringMessageConverter;
import org.springframework.messaging.simp.stomp.StompFrameHandler;
import org.springframework.messaging.simp.stomp.StompHeaders;
import org.springframework.messaging.simp.stomp.StompSession;
import org.springframework.messaging.simp.stomp.StompSessionHandlerAdapter;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.web.socket.WebSocketHttpHeaders;
import org.springframework.web.socket.client.standard.StandardWebSocketClient;
import org.springframework.web.socket.messaging.WebSocketStompClient;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.mysql.MySQLContainer;

// 게이트웨이가 토큰을 검증하고 X-Account-Id를 붙여 넘긴 상황을 헤더로 흉내 낸다.
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
    properties = "live.realtime.relay.enabled=true")
@ActiveProfiles("test")
@Testcontainers
class LiveRealtimeWebSocketIntegrationTest {

  private static final long WAIT_SECONDS = 10;
  // 게이트웨이는 토큰을 떼고 STOMP 프로토콜만 넘긴다고 가정한다.
  private static final String PROTOCOL = "v12.stomp";
  private static final String READY_MARKER = "\"type\":\"READY\"";

  @Container
  static MySQLContainer mysql = new MySQLContainer("mysql:8.4");

  @Container
  static GenericContainer<?> redis = new GenericContainer<>("redis:7-alpine")
      .withExposedPorts(6379);

  @DynamicPropertySource
  static void properties(DynamicPropertyRegistry registry) {
    registry.add("spring.datasource.url", mysql::getJdbcUrl);
    registry.add("spring.datasource.username", mysql::getUsername);
    registry.add("spring.datasource.password", mysql::getPassword);
    registry.add("spring.jpa.hibernate.ddl-auto", () -> "create-drop");
    registry.add("spring.data.redis.host", redis::getHost);
    registry.add("spring.data.redis.port", () -> redis.getMappedPort(6379));
  }

  @MockitoBean
  private LiveQueryService liveQueryService;

  @MockitoBean
  private ShopPermissionService shopPermissionService;

  @Autowired
  private LiveRealtimePublisher liveRealtimePublisher;

  @LocalServerPort
  private int port;

  private final WebSocketStompClient stompClient =
      new WebSocketStompClient(new StandardWebSocketClient());
  private final List<StompSession> sessions = new ArrayList<>();

  {
    stompClient.setMessageConverter(new StringMessageConverter());
  }

  @AfterEach
  void tearDown() {
    sessions.forEach(session -> {
      if (session.isConnected()) {
        session.disconnect();
      }
    });
    sessions.clear();
  }

  @Test
  void 게이트웨이_헤더가_있으면_연결되고_시청자_토픽의_이벤트를_받는다() throws Exception {
    UUID liveUuid = UUID.randomUUID();
    StompSession session = connect(UUID.randomUUID());
    BlockingQueue<String> received = subscribeReady(session, LiveTopics.viewers(liveUuid),
        liveUuid, LiveRealtimeAudience.VIEWERS);

    liveRealtimePublisher.publish(liveUuid, LiveRealtimeAudience.VIEWERS, "TEST", Map.of(
        "hello", "viewers"));

    String body = received.poll(WAIT_SECONDS, TimeUnit.SECONDS);
    assertThat(body).isNotNull();
    assertThat(body).contains("\"type\":\"TEST\"");
    assertThat(body).contains("\"live_id\":\"" + liveUuid + "\"");
    assertThat(body).contains("\"hello\":\"viewers\"");
  }

  @Test
  void 같은_라이브의_이벤트는_번호가_증가한다() throws Exception {
    UUID liveUuid = UUID.randomUUID();
    StompSession session = connect(UUID.randomUUID());
    BlockingQueue<String> received = subscribeReady(session, LiveTopics.viewers(liveUuid),
        liveUuid, LiveRealtimeAudience.VIEWERS);

    liveRealtimePublisher.publish(liveUuid, LiveRealtimeAudience.VIEWERS, "FIRST", "a");
    liveRealtimePublisher.publish(liveUuid, LiveRealtimeAudience.VIEWERS, "SECOND", "b");

    String first = received.poll(WAIT_SECONDS, TimeUnit.SECONDS);
    String second = received.poll(WAIT_SECONDS, TimeUnit.SECONDS);
    assertThat(first).contains("\"seq\":" + seqOf(first));
    assertThat(seqOf(second)).isEqualTo(seqOf(first) + 1);
  }

  @Test
  void 판매자_토픽은_쇼핑몰_관리자이면_구독하고_이벤트를_받는다() throws Exception {
    UUID liveUuid = UUID.randomUUID();
    UUID userId = UUID.randomUUID();
    when(liveQueryService.getShopLive(liveUuid)).thenReturn(shopLive(liveUuid));
    StompSession session = connect(userId);
    BlockingQueue<String> received = subscribeReady(session, LiveTopics.seller(liveUuid),
        liveUuid, LiveRealtimeAudience.SELLER);

    liveRealtimePublisher.publish(liveUuid, LiveRealtimeAudience.SELLER, "SELLER_ONLY", "x");

    String body = received.poll(WAIT_SECONDS, TimeUnit.SECONDS);
    assertThat(body).isNotNull();
    assertThat(body).contains("\"type\":\"SELLER_ONLY\"");
  }

  @Test
  void 판매자_토픽은_쇼핑몰_관리자가_아니면_구독이_거절되어_이벤트를_받지_못한다() throws Exception {
    UUID liveUuid = UUID.randomUUID();
    UUID userId = UUID.randomUUID();
    when(liveQueryService.getShopLive(liveUuid)).thenReturn(shopLive(liveUuid));
    doThrow(new BusinessException(CommonErrorCode.FORBIDDEN))
        .when(shopPermissionService).validateWritable(any(), any());
    StompSession session = connect(userId);
    BlockingQueue<String> received = subscribe(session, LiveTopics.seller(liveUuid));

    liveRealtimePublisher.publish(liveUuid, LiveRealtimeAudience.SELLER, "SELLER_ONLY", "x");

    assertThat(received.poll(3, TimeUnit.SECONDS)).isNull();
  }

  @Test
  void 게이트웨이_헤더가_없으면_핸드셰이크가_거절된다() {
    WebSocketHttpHeaders headers = new WebSocketHttpHeaders();
    headers.setSecWebSocketProtocol(List.of(PROTOCOL));

    assertThatThrownBy(() -> stompClient.connectAsync(url(), headers, new StompHeaders(),
        new StompSessionHandlerAdapter() {
        }).get(WAIT_SECONDS, TimeUnit.SECONDS))
        .isInstanceOf(Exception.class);
  }

  @Test
  void STOMP_프로토콜로_연결된다() throws Exception {
    StompSession session = connect(UUID.randomUUID());

    assertThat(session.isConnected()).isTrue();
  }

  private StompSession connect(UUID userId) throws Exception {
    WebSocketHttpHeaders headers = new WebSocketHttpHeaders();
    headers.setSecWebSocketProtocol(List.of(PROTOCOL));
    headers.add("X-Account-Id", userId.toString());
    StompSession session = stompClient.connectAsync(url(), headers, new StompHeaders(),
        new StompSessionHandlerAdapter() {
        }).get(WAIT_SECONDS, TimeUnit.SECONDS);
    sessions.add(session);
    return session;
  }

  private BlockingQueue<String> subscribe(StompSession session, String destination) {
    BlockingQueue<String> received = new LinkedBlockingQueue<>();
    session.subscribe(destination, new StompFrameHandler() {
      @Override
      public Type getPayloadType(StompHeaders headers) {
        return String.class;
      }

      @Override
      public void handleFrame(StompHeaders headers, Object payload) {
        received.add((String) payload);
      }
    });
    return received;
  }

  // 구독이 서버에 등록되기 전에 발행하면 메시지를 놓친다. READY 메시지가 도달할 때까지 보내서 등록을 확인한다.
  private BlockingQueue<String> subscribeReady(StompSession session, String destination,
      UUID liveUuid, LiveRealtimeAudience audience) throws InterruptedException {
    BlockingQueue<String> received = new LinkedBlockingQueue<>();
    CountDownLatch ready = new CountDownLatch(1);
    session.subscribe(destination, new StompFrameHandler() {
      @Override
      public Type getPayloadType(StompHeaders headers) {
        return String.class;
      }

      @Override
      public void handleFrame(StompHeaders headers, Object payload) {
        String body = (String) payload;
        if (body.contains(READY_MARKER)) {
          ready.countDown();
        } else {
          received.add(body);
        }
      }
    });
    long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(WAIT_SECONDS);
    while (!ready.await(200, TimeUnit.MILLISECONDS)) {
      if (System.nanoTime() > deadline) {
        throw new AssertionError("구독이 서버에 등록되지 않았다");
      }
      liveRealtimePublisher.publish(liveUuid, audience, "READY", "ready");
    }
    return received;
  }

  private static long seqOf(String body) {
    int start = body.indexOf("\"seq\":") + "\"seq\":".length();
    int end = start;
    while (end < body.length() && Character.isDigit(body.charAt(end))) {
      end++;
    }
    return Long.parseLong(body.substring(start, end));
  }

  private String url() {
    return "ws://localhost:" + port + "/ws";
  }

  private static ShopLiveResult shopLive(UUID liveUuid) {
    return new ShopLiveResult(liveUuid, UUID.randomUUID(), LiveStatus.RUNNING,
        LocalDateTime.now(), false);
  }
}
