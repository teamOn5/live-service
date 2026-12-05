package com.teamon5.livepick.livestream.presentation.controller;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.teamon5.livepick.live.domain.enums.LiveStatus;
import com.teamon5.livepick.livestream.application.dto.LivePreflightResult;
import com.teamon5.livepick.livestream.application.facade.LivePreflightFacade;
import com.teamon5.livepick.livestream.application.facade.LiveStartFacade;
import com.teamon5.livepick.livestream.domain.enums.PreflightBlockedReason;
import java.time.LocalDateTime;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class SellerLiveStreamControllerTest {

  private static final UUID USER_ID = UUID.randomUUID();
  private static final UUID LIVE_ID = UUID.randomUUID();
  private static final String PATH = "/api/v1/seller/lives/{liveId}/preflight";
  private static final String START_PATH = "/api/v1/seller/lives/{liveId}/start";

  private final LivePreflightFacade facade = mock(LivePreflightFacade.class);
  private final LiveStartFacade startFacade = mock(LiveStartFacade.class);
  private final MockMvc mockMvc =
      MockMvcBuilders.standaloneSetup(new SellerLiveStreamController(facade, startFacade))
          .build();

  @Test
  void 방송_시작은_200을_응답하고_시작_처리를_호출한다() throws Exception {
    mockMvc.perform(post(START_PATH, LIVE_ID).header("X-User-Id", USER_ID))
        .andExpect(status().isOk());
    verify(startFacade).start(USER_ID, LIVE_ID);
  }

  @Test
  void 방송_시작에서_X_User_Id_헤더가_없으면_400() throws Exception {
    mockMvc.perform(post(START_PATH, LIVE_ID))
        .andExpect(status().isBadRequest());
    verifyNoInteractions(startFacade);
  }

  @Test
  void 송출_사전_점검은_200과_송출_정보를_한국_시간대로_응답한다() throws Exception {
    when(facade.get(USER_ID, LIVE_ID)).thenReturn(new LivePreflightResult(LIVE_ID,
        LiveStatus.CREATED, LocalDateTime.of(2099, 12, 1, 20, 0), "sk_abc",
        "rtmp://ingest/live", true, false, PreflightBlockedReason.BEFORE_SCHEDULED_START,
        "https://play/preview/hls/" + LIVE_ID + ".m3u8"));

    mockMvc.perform(get(PATH, LIVE_ID).header("X-User-Id", USER_ID))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.liveId").value(LIVE_ID.toString()))
        .andExpect(jsonPath("$.data.status").value("CREATED"))
        .andExpect(jsonPath("$.data.scheduledStartAt").value("2099-12-01T20:00:00+09:00"))
        .andExpect(jsonPath("$.data.streamKey").value("sk_abc"))
        .andExpect(jsonPath("$.data.ingestUrl").value("rtmp://ingest/live"))
        .andExpect(jsonPath("$.data.ingestConnected").value(true))
        .andExpect(jsonPath("$.data.canStart").value(false))
        .andExpect(jsonPath("$.data.blockedReason").value("BEFORE_SCHEDULED_START"))
        .andExpect(jsonPath("$.data.previewPlaybackUrl")
            .value("https://play/preview/hls/" + LIVE_ID + ".m3u8"));
  }

  @Test
  void X_User_Id_헤더가_없으면_400() throws Exception {
    mockMvc.perform(get(PATH, LIVE_ID))
        .andExpect(status().isBadRequest());
    verifyNoInteractions(facade);
  }

  @Test
  void 라이브_ID가_UUID가_아니면_400() throws Exception {
    mockMvc.perform(get(PATH, "not-uuid").header("X-User-Id", USER_ID))
        .andExpect(status().isBadRequest());
    verifyNoInteractions(facade);
  }
}
