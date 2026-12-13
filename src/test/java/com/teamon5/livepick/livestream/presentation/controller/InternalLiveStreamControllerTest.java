package com.teamon5.livepick.livestream.presentation.controller;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.teamon5.livepick.livestream.application.service.LiveStreamService;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class InternalLiveStreamControllerTest {

  private static final String CALLBACK_PATH = "/internal/v1/stream-callbacks";

  private final LiveStreamService service = mock(LiveStreamService.class);
  private final MockMvc mockMvc =
      MockMvcBuilders.standaloneSetup(new InternalLiveStreamController(service)).build();

  @Test
  void call이_publish면_토큰과_송출_키로_인증하고_302와_중계_주소를_응답한다() throws Exception {
    when(service.authorizePublish("token", "sk_abc"))
        .thenReturn("rtmp://127.0.0.1:1935/show/live-1");

    mockMvc.perform(post(CALLBACK_PATH).queryParam("token", "token")
            .contentType(MediaType.APPLICATION_FORM_URLENCODED)
            .param("call", "publish")
            .param("app", "live")
            .param("name", "sk_abc"))
        .andExpect(status().isFound())
        .andExpect(header().string("Location", "rtmp://127.0.0.1:1935/show/live-1"));
  }

  @Test
  void call이_publish_done이면_토큰과_송출_키로_종료를_처리하고_200() throws Exception {
    mockMvc.perform(post(CALLBACK_PATH).queryParam("token", "token")
            .contentType(MediaType.APPLICATION_FORM_URLENCODED)
            .param("call", "publish_done")
            .param("name", "sk_abc"))
        .andExpect(status().isOk());
    verify(service).endPublish("token", "sk_abc");
  }

  @Test
  void call이_update_publish면_송출_유지를_처리하고_200() throws Exception {
    mockMvc.perform(post(CALLBACK_PATH).queryParam("token", "token")
            .contentType(MediaType.APPLICATION_FORM_URLENCODED)
            .param("call", "update_publish")
            .param("name", "sk_abc"))
        .andExpect(status().isOk());
    verify(service).keepPublish("token", "sk_abc");
  }

  @Test
  void 토큰이_없으면_null로_넘겨_서비스가_판단한다() throws Exception {
    mockMvc.perform(post(CALLBACK_PATH)
            .contentType(MediaType.APPLICATION_FORM_URLENCODED)
            .param("call", "publish_done")
            .param("name", "sk_abc"))
        .andExpect(status().isOk());
    verify(service).endPublish(null, "sk_abc");
  }

  @Test
  void name이_없으면_400() throws Exception {
    mockMvc.perform(post(CALLBACK_PATH).queryParam("token", "token")
            .contentType(MediaType.APPLICATION_FORM_URLENCODED)
            .param("call", "publish"))
        .andExpect(status().isBadRequest());
    verifyNoInteractions(service);
  }

  @Test
  void 알_수_없는_call이면_처리하지_않는다() throws Exception {
    mockMvc.perform(post(CALLBACK_PATH).queryParam("token", "token")
            .contentType(MediaType.APPLICATION_FORM_URLENCODED)
            .param("call", "play")
            .param("name", "sk_abc"))
        .andExpect(status().is4xxClientError());
    verifyNoInteractions(service);
  }

  @Test
  void 미리보기_인증은_원래_경로와_사용자_ID로_확인하고_200() throws Exception {
    UUID userId = UUID.randomUUID();

    mockMvc.perform(get("/internal/v1/lives/preview-auth")
            .header("X-Original-URI", "/preview/hls/live-1.m3u8")
            .header("X-User-Id", userId))
        .andExpect(status().isOk());
    verify(service).authorizePreview("/preview/hls/live-1.m3u8", userId);
  }
}
