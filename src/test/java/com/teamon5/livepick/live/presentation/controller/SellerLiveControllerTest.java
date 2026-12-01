package com.teamon5.livepick.live.presentation.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.msa.common.core.page.PageResult;
import com.teamon5.livepick.live.application.dto.SellerLiveSearchCondition;
import com.teamon5.livepick.live.application.dto.SellerLiveStatusCountCondition;
import com.teamon5.livepick.live.application.service.SellerLiveQueryService;
import com.teamon5.livepick.live.domain.enums.LiveCategory;
import com.teamon5.livepick.live.domain.enums.LiveStatus;
import com.teamon5.livepick.live.domain.enums.SellerLiveSort;
import com.teamon5.livepick.live.domain.model.LiveReadModel;
import com.teamon5.livepick.live.domain.model.LiveReadModel.Product;
import com.teamon5.livepick.liveproduct.domain.enums.StockStatus;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class SellerLiveControllerTest {

  private static final UUID SHOP_ID = UUID.randomUUID();
  private static final UUID USER_ID = UUID.randomUUID();

  private final SellerLiveQueryService service = mock(SellerLiveQueryService.class);
  private final MockMvc mockMvc =
      MockMvcBuilders.standaloneSetup(new SellerLiveController(service)).build();

  @Test
  void 쿼리를_조회_조건으로_바꾸고_목록을_PageResult로_응답한다() throws Exception {
    LiveReadModel live = runningLive();
    when(service.search(eq(USER_ID), any())).thenReturn(PageResult.of(List.of(live), 0, 10, 1));

    mockMvc.perform(get("/api/v1/seller/lives")
            .header("X-User-Id", USER_ID)
            .param("shop_id", SHOP_ID.toString())
            .param("status", "RUNNING,PAUSED")
            .param("category", "FASHION")
            .param("keyword", " 니트 ")
            .param("sort", "SCHEDULED")
            .param("size", "10"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.content[0].category").value("FASHION"))
        .andExpect(jsonPath("$.data.content[0].productCount").value(2))
        .andExpect(jsonPath("$.data.content[0].productPreviewName").value("코튼 자켓"))
        .andExpect(jsonPath("$.data.content[0].viewerCount").doesNotExist())
        .andExpect(jsonPath("$.data.totalElements").value(1));

    ArgumentCaptor<SellerLiveSearchCondition> captor =
        ArgumentCaptor.forClass(SellerLiveSearchCondition.class);
    verify(service).search(eq(USER_ID), captor.capture());
    assertThat(captor.getValue()).isEqualTo(new SellerLiveSearchCondition(SHOP_ID,
        List.of(LiveStatus.RUNNING, LiveStatus.PAUSED), LiveCategory.FASHION, "니트",
        SellerLiveSort.SCHEDULED, 0, 10));
  }

  @Test
  void 상태별_개수를_탭_단위로_합쳐_응답한다() throws Exception {
    when(service.countByStatus(eq(USER_ID), any())).thenReturn(Map.of(LiveStatus.RUNNING, 2L,
        LiveStatus.PAUSED, 1L, LiveStatus.CREATED, 4L, LiveStatus.CANCELED, 1L));

    mockMvc.perform(get("/api/v1/seller/lives/status-counts")
            .header("X-User-Id", USER_ID)
            .param("shop_id", SHOP_ID.toString())
            .param("category", "BEAUTY"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.all").value(8))
        .andExpect(jsonPath("$.data.live").value(3))
        .andExpect(jsonPath("$.data.waiting").value(4))
        .andExpect(jsonPath("$.data.ended").value(0))
        .andExpect(jsonPath("$.data.canceled").value(1));

    verify(service).countByStatus(USER_ID,
        new SellerLiveStatusCountCondition(SHOP_ID, LiveCategory.BEAUTY, null));
  }

  @Test
  void 페이지_크기가_50을_넘으면_400() throws Exception {
    mockMvc.perform(get("/api/v1/seller/lives")
            .header("X-User-Id", USER_ID)
            .param("shop_id", SHOP_ID.toString())
            .param("size", "51"))
        .andExpect(status().isBadRequest());
    verifyNoInteractions(service);
  }

  @Test
  void shop_id가_없으면_400() throws Exception {
    mockMvc.perform(get("/api/v1/seller/lives").header("X-User-Id", USER_ID))
        .andExpect(status().isBadRequest());
    verifyNoInteractions(service);
  }

  private LiveReadModel runningLive() {
    Instant now = Instant.parse("2026-12-01T11:00:00Z");
    List<Product> products = List.of(
        new Product(UUID.randomUUID(), UUID.randomUUID(), "니트 가디건", "M", null, 39000L, 0,
            39000L, StockStatus.IN_STOCK, 2),
        new Product(UUID.randomUUID(), UUID.randomUUID(), "코튼 자켓", "L", null, 59000L, 0,
            59000L, StockStatus.IN_STOCK, 1));
    return new LiveReadModel(UUID.randomUUID(), LiveStatus.RUNNING, null, null, "겨울 니트",
        null, null, LiveCategory.FASHION, List.of(), now,
        now.plusSeconds(3600), now.plusSeconds(600), now, null, null, null, List.of(), products,
        List.of(), false, true, null, null, null, null, null, 0L, false, 0L, null, now, now);
  }
}
