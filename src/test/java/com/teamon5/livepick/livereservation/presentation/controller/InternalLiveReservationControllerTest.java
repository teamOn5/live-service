package com.teamon5.livepick.livereservation.presentation.controller;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.teamon5.livepick.livereservation.application.service.LiveReservationQueryService;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class InternalLiveReservationControllerTest {

  private static final UUID LIVE_ID = UUID.randomUUID();
  private static final UUID USER_ID = UUID.randomUUID();

  private final LiveReservationQueryService service = mock(LiveReservationQueryService.class);
  private final MockMvc mockMvc = MockMvcBuilders
      .standaloneSetup(new InternalLiveReservationController(service)).build();

  @Test
  void 라이브의_예약자_목록을_200과_사용자_ID_목록으로_응답한다() throws Exception {
    when(service.findReservedUserIds(LIVE_ID)).thenReturn(List.of(USER_ID));

    mockMvc.perform(get("/internal/v1/lives/{liveId}/reservations", LIVE_ID))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.liveId").value(LIVE_ID.toString()))
        .andExpect(jsonPath("$.data.userIds[0]").value(USER_ID.toString()));
  }

  @Test
  void 예약자가_없으면_빈_목록으로_200을_응답한다() throws Exception {
    when(service.findReservedUserIds(LIVE_ID)).thenReturn(List.of());

    mockMvc.perform(get("/internal/v1/lives/{liveId}/reservations", LIVE_ID))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.userIds").isEmpty());
  }
}
