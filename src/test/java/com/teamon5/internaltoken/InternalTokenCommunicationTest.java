package com.teamon5.internaltoken;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import com.msa.common.web.response.ApiResponse;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

@SpringBootTest(
    classes = InternalTokenCommunicationTest.TestApp.class,
    webEnvironment = SpringBootTest.WebEnvironment.DEFINED_PORT,
    properties = {
        "server.port=" + InternalTokenCommunicationTest.PORT,
        "common.auth.internal-token.mode=ENFORCE",
        "common.auth.internal-token.secret=test-internal-token-secret-0123456789",
        "eureka.client.enabled=false"
    })
@ActiveProfiles("test")
class InternalTokenCommunicationTest {

  static final String PORT = "18181";
  private static final String PATH = "/internal-check/ping";

  @Autowired
  private PingClient pingClient;

  @Test
  void 서명한_Feign_호출은_ENFORCE_수신_측을_통과하고_DTO를_주고받는다() {
    ResponseEntity<ApiResponse<InternalPingResponse>> response =
        pingClient.ping(new InternalPingRequest("hello"));

    assertThat(response.getStatusCode().value()).isEqualTo(200);
    assertThat(response.getBody().data()).isEqualTo(new InternalPingResponse("hello"));
  }

  @Test
  void 서명_없는_호출은_ENFORCE_수신_측에서_401로_막힌다() throws Exception {
    HttpResponse<String> response = HttpClient.newHttpClient().send(
        HttpRequest.newBuilder(URI.create("http://localhost:" + PORT + PATH))
            .header("Content-Type", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString("{\"message\":\"hello\"}"))
            .build(),
        HttpResponse.BodyHandlers.ofString());

    assertThat(response.statusCode()).isEqualTo(401);
  }

  @SpringBootApplication
  @EnableFeignClients
  static class TestApp {
  }

  @FeignClient(name = "localhost", url = "http://localhost:" + PORT)
  interface PingClient {

    @PostMapping(PATH)
    ResponseEntity<ApiResponse<InternalPingResponse>> ping(@RequestBody InternalPingRequest request);
  }
}
