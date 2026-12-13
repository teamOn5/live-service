package com.teamon5.livepick.live.presentation.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.msa.common.auth.CurrentUserArgumentResolver;
import com.msa.common.core.error.BusinessException;
import com.msa.common.web.exception.GlobalExceptionHandler;
import com.teamon5.livepick.live.application.dto.LiveChatSettingResult;
import com.teamon5.livepick.live.application.facade.LiveChatSettingFacade;
import com.teamon5.livepick.live.domain.exception.LiveErrorCode;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class SellerLiveChatSettingControllerTest {

  private static final UUID SHOP_ID = UUID.randomUUID();
  private static final UUID USER_ID = UUID.randomUUID();
  private static final String PATH = "/api/v1/seller/shops/{shopId}/lives/{liveId}/chat-setting";

  private final LiveChatSettingFacade facade = mock(LiveChatSettingFacade.class);
  private final MockMvc mockMvc = MockMvcBuilders
      .standaloneSetup(new SellerLiveChatSettingController(facade))
      .setCustomArgumentResolvers(new CurrentUserArgumentResolver())
      .setControllerAdvice(new GlobalExceptionHandler())
      .build();

  @Test
  void 판매자가_채팅_설정을_바꾸면_200과_변경된_값을_응답한다() throws Exception {
    UUID liveId = UUID.randomUUID();
    when(facade.changeChatEnabled(any(), any(), any(), anyBoolean()))
        .thenReturn(new LiveChatSettingResult(liveId, false));

    mockMvc.perform(patch(PATH, SHOP_ID, liveId)
            .header("X-Account-Id", USER_ID)
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"chatEnabled\": false}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.liveId").value(liveId.toString()))
        .andExpect(jsonPath("$.data.chatEnabled").value(false));
  }

  @Test
  void chatEnabled가_없으면_400이고_변경하지_않는다() throws Exception {
    mockMvc.perform(patch(PATH, SHOP_ID, UUID.randomUUID())
            .header("X-Account-Id", USER_ID)
            .contentType(MediaType.APPLICATION_JSON)
            .content("{}"))
        .andExpect(status().isBadRequest());

    verifyNoInteractions(facade);
  }

  @Test
  void 종료된_라이브면_409를_응답한다() throws Exception {
    when(facade.changeChatEnabled(any(), any(), any(), anyBoolean()))
        .thenThrow(new BusinessException(LiveErrorCode.CHAT_SETTING_NOT_ALLOWED));

    mockMvc.perform(patch(PATH, SHOP_ID, UUID.randomUUID())
            .header("X-Account-Id", USER_ID)
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"chatEnabled\": true}"))
        .andExpect(status().isConflict());
  }
}
