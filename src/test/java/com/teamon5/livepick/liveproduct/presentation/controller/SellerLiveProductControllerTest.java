package com.teamon5.livepick.liveproduct.presentation.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.msa.common.auth.CurrentUserArgumentResolver;
import com.msa.common.web.exception.GlobalExceptionHandler;
import com.teamon5.livepick.liveproduct.application.dto.LiveProductCommand;
import com.teamon5.livepick.liveproduct.application.facade.LiveProductFacade;
import com.teamon5.livepick.liveproduct.domain.model.LiveProduct;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class SellerLiveProductControllerTest {

  private static final String PATH = "/api/v1/seller/shops/{shopId}/lives/{liveId}/products";
  private static final UUID SHOP_ID = UUID.randomUUID();
  private static final UUID LIVE_ID = UUID.randomUUID();
  private static final UUID USER_ID = UUID.randomUUID();
  private static final UUID PRODUCT_ID = UUID.fromString("22222222-2222-4222-8222-222222222222");
  private static final UUID OPTION_ID = UUID.fromString("33333333-3333-4333-8333-333333333333");
  private static final String ADD_BODY = """
      {
        "products": [{
          "productId": "22222222-2222-4222-8222-222222222222",
          "productOptionId": "33333333-3333-4333-8333-333333333333"
        }]
      }
      """;

  private final LiveProductFacade facade = mock(LiveProductFacade.class);
  private final MockMvc mockMvc = MockMvcBuilders
      .standaloneSetup(new SellerLiveProductController(facade)).setCustomArgumentResolvers(new CurrentUserArgumentResolver())
        .setControllerAdvice(new GlobalExceptionHandler()).build();

  @Test
  @SuppressWarnings("unchecked")
  void 상품을_추가하면_201과_추가된_상품을_응답한다() throws Exception {
    when(facade.add(eq(SHOP_ID), eq(USER_ID), eq(LIVE_ID), anyList())).thenReturn(List.of(
        new LiveProduct(LIVE_ID, PRODUCT_ID, OPTION_ID, 3, LocalDateTime.of(2026, 12, 1, 9, 0))));

    mockMvc.perform(post(PATH, SHOP_ID, LIVE_ID)
            .header("X-Account-Id", USER_ID)
            .contentType(MediaType.APPLICATION_JSON)
            .content(ADD_BODY))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.data.products[0].productId").value(PRODUCT_ID.toString()))
        .andExpect(jsonPath("$.data.products[0].productOptionId").value(OPTION_ID.toString()))
        .andExpect(jsonPath("$.data.products[0].displayOrder").value(3));

    ArgumentCaptor<List<LiveProductCommand>> captor = ArgumentCaptor.forClass(List.class);
    verify(facade).add(eq(SHOP_ID), eq(USER_ID), eq(LIVE_ID), captor.capture());
    assertThat(captor.getValue()).containsExactly(new LiveProductCommand(PRODUCT_ID, OPTION_ID));
  }

  @Test
  void 추가할_상품이_없으면_400() throws Exception {
    mockMvc.perform(post(PATH, SHOP_ID, LIVE_ID)
            .header("X-Account-Id", USER_ID)
            .contentType(MediaType.APPLICATION_JSON)
            .content("{ \"products\": [] }"))
        .andExpect(status().isBadRequest());
    verifyNoInteractions(facade);
  }

  @Test
  void 상품_옵션_ID가_없으면_400() throws Exception {
    mockMvc.perform(post(PATH, SHOP_ID, LIVE_ID)
            .header("X-Account-Id", USER_ID)
            .contentType(MediaType.APPLICATION_JSON)
            .content("{ \"products\": [{ \"productId\": \"" + PRODUCT_ID + "\" }] }"))
        .andExpect(status().isBadRequest());
    verifyNoInteractions(facade);
  }

  @Test
  void 사용자_ID_헤더가_없으면_401() throws Exception {
    mockMvc.perform(post(PATH, SHOP_ID, LIVE_ID)
            .contentType(MediaType.APPLICATION_JSON)
            .content(ADD_BODY))
        .andExpect(status().isUnauthorized());
    mockMvc.perform(delete(PATH + "/{productOptionId}", SHOP_ID, LIVE_ID, OPTION_ID))
        .andExpect(status().isUnauthorized());
    verifyNoInteractions(facade);
  }

  @Test
  void 상품을_삭제하면_200을_응답한다() throws Exception {
    mockMvc.perform(delete(PATH + "/{productOptionId}", SHOP_ID, LIVE_ID, OPTION_ID)
            .header("X-Account-Id", USER_ID))
        .andExpect(status().isOk());

    verify(facade).remove(SHOP_ID, USER_ID, LIVE_ID, OPTION_ID);
  }

  @Test
  void 상품_옵션_ID가_UUID_형식이_아니면_400() throws Exception {
    mockMvc.perform(delete(PATH + "/{productOptionId}", SHOP_ID, LIVE_ID, "not-a-uuid")
            .header("X-Account-Id", USER_ID))
        .andExpect(status().isBadRequest());
    verifyNoInteractions(facade);
  }
}
