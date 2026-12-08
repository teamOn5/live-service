package com.teamon5.livepick.livereplay.presentation.controller;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.teamon5.livepick.livereplay.application.dto.LiveReplayResult;
import com.teamon5.livepick.livereplay.application.service.LiveReplayService;
import com.teamon5.livepick.livereplay.domain.enums.ReplayStatus;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class InternalRecordingControllerTest {

  private static final String CALLBACK_PATH = "/internal/v1/recording-callbacks";

  private final LiveReplayService service = mock(LiveReplayService.class);
  private final MockMvc mockMvc =
      MockMvcBuilders.standaloneSetup(new InternalRecordingController(service)).build();

  @Test
  void call이_record_done이면_녹화를_접수하고_다시보기_상태를_응답한다() throws Exception {
    UUID liveUuid = UUID.randomUUID();
    when(service.acceptRecording("token", "sk_abc", "/var/rec/sk_abc-1.flv"))
        .thenReturn(new LiveReplayResult(liveUuid, ReplayStatus.PROCESSING));

    mockMvc.perform(post(CALLBACK_PATH).queryParam("token", "token")
            .contentType(MediaType.APPLICATION_FORM_URLENCODED)
            .param("call", "record_done")
            .param("app", "live")
            .param("name", "sk_abc")
            .param("path", "/var/rec/sk_abc-1.flv"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.liveId").value(liveUuid.toString()))
        .andExpect(jsonPath("$.data.replayStatus").value("PROCESSING"));
  }

  @Test
  void path가_없으면_400() throws Exception {
    mockMvc.perform(post(CALLBACK_PATH).queryParam("token", "token")
            .contentType(MediaType.APPLICATION_FORM_URLENCODED)
            .param("call", "record_done")
            .param("name", "sk_abc"))
        .andExpect(status().isBadRequest());
    verifyNoInteractions(service);
  }

  @Test
  void 알_수_없는_call이면_처리하지_않는다() throws Exception {
    mockMvc.perform(post(CALLBACK_PATH).queryParam("token", "token")
            .contentType(MediaType.APPLICATION_FORM_URLENCODED)
            .param("call", "play")
            .param("name", "sk_abc")
            .param("path", "/var/rec/sk_abc-1.flv"))
        .andExpect(status().is4xxClientError());
    verifyNoInteractions(service);
  }

  @Test
  void 토큰을_null로_넘겨_서비스가_판단한다() throws Exception {
    when(service.acceptRecording(null, "sk_abc", "/var/rec/sk_abc-1.flv"))
        .thenReturn(new LiveReplayResult(UUID.randomUUID(), ReplayStatus.PROCESSING));

    mockMvc.perform(post(CALLBACK_PATH)
            .contentType(MediaType.APPLICATION_FORM_URLENCODED)
            .param("call", "record_done")
            .param("name", "sk_abc")
            .param("path", "/var/rec/sk_abc-1.flv"))
        .andExpect(status().isOk());
    verify(service).acceptRecording(null, "sk_abc", "/var/rec/sk_abc-1.flv");
  }
}
