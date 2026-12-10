package com.teamon5.livepick.live.presentation.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.msa.common.auth.CurrentUserArgumentResolver;
import com.msa.common.core.page.PageResult;
import com.teamon5.livepick.live.application.dto.LiveCategoryResult;
import com.teamon5.livepick.live.application.dto.LiveListResult;
import com.teamon5.livepick.live.application.dto.LiveSearchCondition;
import com.teamon5.livepick.live.application.dto.LiveSummary;
import com.teamon5.livepick.live.application.service.LiveCategoryQueryService;
import com.teamon5.livepick.live.application.service.LiveQueryService;
import com.teamon5.livepick.live.domain.enums.LiveCategory;
import com.teamon5.livepick.live.domain.enums.LiveScope;
import com.teamon5.livepick.live.domain.enums.LiveSort;
import com.teamon5.livepick.live.domain.enums.LiveStatus;
import com.teamon5.livepick.live.domain.enums.LiveStatusFilter;
import com.teamon5.livepick.live.domain.enums.ShopStatus;
import com.teamon5.livepick.live.domain.model.LiveReadModel;
import com.teamon5.livepick.live.domain.model.LiveReadModel.Coupon;
import com.teamon5.livepick.live.domain.model.LiveReadModel.Host;
import com.teamon5.livepick.live.domain.model.LiveReadModel.MediaImage;
import com.teamon5.livepick.live.domain.model.LiveReadModel.Notice;
import com.teamon5.livepick.live.domain.model.LiveReadModel.Product;
import com.teamon5.livepick.live.domain.model.LiveReadModel.Replay;
import com.teamon5.livepick.live.domain.model.LiveReadModel.Shop;
import com.teamon5.livepick.livecoupon.domain.enums.DiscountType;
import com.teamon5.livepick.liveproduct.domain.enums.StockStatus;
import com.teamon5.livepick.livereplay.domain.enums.ReplayStatus;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class LiveControllerTest {

  private static final UUID USER_ID = UUID.randomUUID();
  private static final Instant NOW = Instant.parse("2026-12-01T11:00:00Z");

  private final LiveQueryService service = mock(LiveQueryService.class);
  private final LiveCategoryQueryService categoryService = mock(LiveCategoryQueryService.class);
  private final MockMvc mockMvc =
      MockMvcBuilders.standaloneSetup(new LiveController(service, categoryService)).setCustomArgumentResolvers(new CurrentUserArgumentResolver()).build();

  @Test
  void 헤더와_쿼리를_조회_조건으로_바꾸고_카드_목록과_상태_개수를_응답한다() throws Exception {
    LiveReadModel live = runningLive();
    when(service.search(any())).thenReturn(new LiveListResult(
        PageResult.of(List.of(new LiveSummary(live, 2410L, true)), 0, 12, 1),
        Map.of(LiveStatus.RUNNING, 2L, LiveStatus.PAUSED, 1L, LiveStatus.CREATED, 4L,
            LiveStatus.TERMINATED, 10L)));

    mockMvc.perform(get("/api/v1/lives")
            .header("X-Account-Id", USER_ID)
            .param("scope", "RESERVED")
            .param("status", "WAITING")
            .param("category", "FASHION")
            .param("keyword", " 니트 ")
            .param("sort", "SCHEDULED"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.page.content[0].liveId").value(live.liveUuid().toString()))
        .andExpect(jsonPath("$.data.page.content[0].thumbnailUrl").value("https://cdn/thumb.png"))
        .andExpect(jsonPath("$.data.page.content[0].viewerCount").value(2410))
        .andExpect(jsonPath("$.data.page.content[0].shop.name").value("니트공방"))
        .andExpect(jsonPath("$.data.page.content[0].productCount").value(2))
        .andExpect(jsonPath("$.data.page.content[0].productThumbnails.length()").value(2))
        .andExpect(jsonPath("$.data.page.content[0].productThumbnails[0]")
            .value("https://cdn/jacket.png"))
        .andExpect(jsonPath("$.data.page.content[0].couponBenefit.maxDiscountAmount")
            .value(10000))
        .andExpect(jsonPath("$.data.page.content[0].isReserved").value(true))
        .andExpect(jsonPath("$.data.page.totalElements").value(1))
        .andExpect(jsonPath("$.data.statusCounts.all").value(17))
        .andExpect(jsonPath("$.data.statusCounts.live").value(3))
        .andExpect(jsonPath("$.data.statusCounts.waiting").value(4))
        .andExpect(jsonPath("$.data.statusCounts.ended").value(10));

    verify(service).search(new LiveSearchCondition(USER_ID, LiveScope.RESERVED,
        LiveStatusFilter.WAITING, LiveCategory.FASHION, "니트", LiveSort.SCHEDULED, 0, 12));
  }

  @Test
  void 쿼리가_없으면_전체_최신순_12개로_조회한다() throws Exception {
    when(service.search(any())).thenReturn(
        new LiveListResult(PageResult.of(List.of(), 0, 12, 0), Map.of()));

    mockMvc.perform(get("/api/v1/lives"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.statusCounts.all").value(0));

    verify(service).search(new LiveSearchCondition(null, LiveScope.ALL, null, null, null,
        LiveSort.LATEST, 0, 12));
  }

  @Test
  void 페이지_크기가_50을_넘으면_400() throws Exception {
    mockMvc.perform(get("/api/v1/lives").param("size", "51"))
        .andExpect(status().isBadRequest());
    verifyNoInteractions(service);
  }

  @Test
  void 지원하지_않는_정렬_값이면_400() throws Exception {
    mockMvc.perform(get("/api/v1/lives").param("sort", "POPULAR"))
        .andExpect(status().isBadRequest());
    verifyNoInteractions(service);
  }

  @Test
  void 없는_상태_값이면_400() throws Exception {
    mockMvc.perform(get("/api/v1/lives").param("status", "CANCELED"))
        .andExpect(status().isBadRequest());
    verifyNoInteractions(service);
  }

  @Test
  void 서비스가_반환한_카테고리를_순서대로_응답한다() throws Exception {
    when(categoryService.getCategories()).thenReturn(List.of(
        new LiveCategoryResult("FASHION", "패션"),
        new LiveCategoryResult("BEAUTY", "뷰티")));

    mockMvc.perform(get("/api/v1/lives/categories"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.length()").value(2))
        .andExpect(jsonPath("$.data[0].code").value("FASHION"))
        .andExpect(jsonPath("$.data[0].name").value("패션"))
        .andExpect(jsonPath("$.data[1].code").value("BEAUTY"))
        .andExpect(jsonPath("$.data[1].name").value("뷰티"));
  }

  @Test
  void 방송_중인_라이브_상세를_노출_순서대로_응답한다() throws Exception {
    LiveReadModel live = detailLive(LiveStatus.RUNNING, null);
    when(service.getDetail(live.liveUuid(), USER_ID))
        .thenReturn(new LiveSummary(live, 1532L, true));

    mockMvc.perform(get("/api/v1/lives/{liveId}", live.liveUuid())
            .header("X-Account-Id", USER_ID))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.liveId").value(live.liveUuid().toString()))
        .andExpect(jsonPath("$.data.status").value("RUNNING"))
        .andExpect(jsonPath("$.data.viewerCount").value(1532))
        .andExpect(jsonPath("$.data.shop.name").value("니트공방"))
        .andExpect(jsonPath("$.data.hosts[0].nickname").value("유진"))
        .andExpect(jsonPath("$.data.hosts[0].profileImageUrl").value("https://cdn/host.png"))
        .andExpect(jsonPath("$.data.products.length()").value(3))
        .andExpect(jsonPath("$.data.products[0].productName").value("코튼 자켓"))
        .andExpect(jsonPath("$.data.products[0].displayOrder").value(1))
        .andExpect(jsonPath("$.data.products[2].stockStatus").value("SOLD_OUT"))
        .andExpect(jsonPath("$.data.coupons[1].maxDiscountAmount").value(10000))
        .andExpect(jsonPath("$.data.notice.content").value("전원 무료배송"))
        .andExpect(jsonPath("$.data.playbackUrl").value("https://play/live.m3u8"))
        .andExpect(jsonPath("$.data.replay").doesNotExist())
        .andExpect(jsonPath("$.data.isReserved").value(true));
  }

  @Test
  void 종료된_라이브는_재생_주소_없이_다시_보기를_응답한다() throws Exception {
    LiveReadModel live = detailLive(LiveStatus.TERMINATED,
        new Replay(ReplayStatus.READY, "https://cdn/replay.m3u8", 3900));
    when(service.getDetail(live.liveUuid(), USER_ID))
        .thenReturn(new LiveSummary(live, null, false));

    mockMvc.perform(get("/api/v1/lives/{liveId}", live.liveUuid())
            .header("X-Account-Id", USER_ID))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.viewerCount").doesNotExist())
        .andExpect(jsonPath("$.data.playbackUrl").doesNotExist())
        .andExpect(jsonPath("$.data.replay.status").value("READY"))
        .andExpect(jsonPath("$.data.replay.durationSec").value(3900));
  }

  @Test
  void 취소된_라이브는_ID와_상태만_응답한다() throws Exception {
    LiveReadModel live = detailLive(LiveStatus.CANCELED, null);
    when(service.getDetail(live.liveUuid(), USER_ID))
        .thenReturn(new LiveSummary(live, null, false));

    mockMvc.perform(get("/api/v1/lives/{liveId}", live.liveUuid())
            .header("X-Account-Id", USER_ID))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.liveId").value(live.liveUuid().toString()))
        .andExpect(jsonPath("$.data.status").value("CANCELED"))
        .andExpect(jsonPath("$.data.title").doesNotExist());
  }

  @Test
  void 라이브_ID가_UUID가_아니면_400() throws Exception {
    mockMvc.perform(get("/api/v1/lives/{liveId}", "not-uuid").header("X-Account-Id", USER_ID))
        .andExpect(status().isBadRequest());
    verifyNoInteractions(service);
  }

  private LiveReadModel detailLive(LiveStatus status, Replay replay) {
    LiveReadModel base = runningLive();
    return new LiveReadModel(base.liveUuid(), status, null, null, base.title(), "니트 소개",
        base.thumbnail(), base.category(), base.hashtags(), NOW, NOW.plusSeconds(3600), null,
        NOW, null, null, base.shop(),
        List.of(new Host("유진", new MediaImage(UUID.randomUUID(), "https://cdn/host.png"), 1)),
        base.products(), base.coupons(), true, true, null, "https://play/live.m3u8",
        new Notice("전원 무료배송", NOW), replay, null, 1532L, 0L, false, 0L, null, NOW, NOW);
  }

  private LiveReadModel runningLive() {
    MediaImage thumbnail = new MediaImage(UUID.randomUUID(), "https://cdn/thumb.png");
    UUID jacket = UUID.randomUUID();
    List<Product> products = List.of(
        new Product(UUID.randomUUID(), UUID.randomUUID(), "니트 가디건", "M",
            "https://cdn/cardigan.png", 39000L, 0, 39000L, StockStatus.IN_STOCK, 2),
        new Product(jacket, UUID.randomUUID(), "코튼 자켓", "L", "https://cdn/jacket.png",
            59000L, 0, 59000L, StockStatus.IN_STOCK, 1),
        new Product(jacket, UUID.randomUUID(), "코튼 자켓", "XL", "https://cdn/jacket.png",
            59000L, 0, 59000L, StockStatus.SOLD_OUT, 3));
    List<Coupon> coupons = List.of(
        new Coupon(UUID.randomUUID(), "정액", DiscountType.AMOUNT, 3000L, null, 0L, null, 0, true,
            NOW),
        new Coupon(UUID.randomUUID(), "정률", DiscountType.PERCENT, 10L, 10000L, 0L, null, 0,
            true, NOW));
    return new LiveReadModel(UUID.randomUUID(), LiveStatus.RUNNING, null, null, "겨울 니트",
        null, thumbnail, LiveCategory.FASHION, List.of("니트"), NOW, NOW.plusSeconds(3600),
        null, NOW, null, null,
        new Shop(UUID.randomUUID(), "니트공방", "https://cdn/logo.png", ShopStatus.ACTIVE),
        List.of(), products, coupons, true, true, null, null, null, null, null, 2410L, 0L, false,
        0L,
        null, NOW, NOW);
  }
}
