package com.teamon5.livepick.livereservation.presentation.controller;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.msa.common.auth.CurrentUserArgumentResolver;
import com.teamon5.livepick.livereservation.application.service.LiveReservationCommandService;
import com.teamon5.livepick.livereservation.domain.model.LiveReservation;
import java.time.LocalDateTime;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class LiveReservationControllerTest {

  private static final UUID USER_ID = UUID.randomUUID();
  private static final UUID LIVE_ID = UUID.randomUUID();

  private final LiveReservationCommandService service =
      mock(LiveReservationCommandService.class);
  private final MockMvc mockMvc =
      MockMvcBuilders.standaloneSetup(new LiveReservationController(service)).setCustomArgumentResolvers(new CurrentUserArgumentResolver()).build();

  @Test
  void 예약하면_201과_예약_정보를_한국_시간대로_응답한다() throws Exception {
    when(service.reserve(LIVE_ID, USER_ID)).thenReturn(LiveReservation.restore(1L, LIVE_ID,
        USER_ID, LocalDateTime.of(2026, 11, 25, 10, 0)));

    mockMvc.perform(post("/api/v1/lives/{liveId}/reservations", LIVE_ID)
            .header("X-Account-Id", USER_ID))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.data.liveId").value(LIVE_ID.toString()))
        .andExpect(jsonPath("$.data.isReserved").value(true))
        .andExpect(jsonPath("$.data.reservedAt").value("2026-11-25T10:00:00+09:00"));
  }

  @Test
  void 헤더가_없으면_사용자_ID_없이_서비스를_호출한다() throws Exception {
    when(service.reserve(LIVE_ID, null)).thenReturn(LiveReservation.restore(1L, LIVE_ID,
        USER_ID, LocalDateTime.of(2026, 11, 25, 10, 0)));

    mockMvc.perform(post("/api/v1/lives/{liveId}/reservations", LIVE_ID));

    verify(service).reserve(LIVE_ID, null);
  }

  @Test
  void 라이브_ID가_UUID가_아니면_400() throws Exception {
    mockMvc.perform(post("/api/v1/lives/{liveId}/reservations", "not-uuid")
            .header("X-Account-Id", USER_ID))
        .andExpect(status().isBadRequest());
    verifyNoInteractions(service);
  }

  @Test
  void 예약을_취소하면_204를_응답한다() throws Exception {
    mockMvc.perform(delete("/api/v1/lives/{liveId}/reservations/me", LIVE_ID)
            .header("X-Account-Id", USER_ID))
        .andExpect(status().isNoContent());
    verify(service).cancel(LIVE_ID, USER_ID);
  }

  @Test
  void 라이브_ID가_UUID가_아니면_취소도_400() throws Exception {
    mockMvc.perform(delete("/api/v1/lives/{liveId}/reservations/me", "not-uuid")
            .header("X-Account-Id", USER_ID))
        .andExpect(status().isBadRequest());
    verifyNoInteractions(service);
  }
}
