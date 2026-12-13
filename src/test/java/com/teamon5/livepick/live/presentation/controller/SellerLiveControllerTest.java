package com.teamon5.livepick.live.presentation.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.msa.common.auth.CurrentUserArgumentResolver;
import com.msa.common.web.exception.GlobalExceptionHandler;
import com.msa.common.core.page.PageResult;
import com.teamon5.livepick.live.application.dto.LiveCancelResult;
import com.teamon5.livepick.live.application.dto.LiveCreateCommand;
import com.teamon5.livepick.live.application.dto.LiveCreateResult;
import com.teamon5.livepick.live.application.dto.SellerLiveDetailResult;
import com.teamon5.livepick.live.application.dto.SellerLiveSearchCondition;
import com.teamon5.livepick.live.application.dto.SellerLiveStatusCountCondition;
import com.teamon5.livepick.live.application.facade.LiveCancelFacade;
import com.teamon5.livepick.live.application.facade.LiveCreateFacade;
import com.teamon5.livepick.live.application.facade.LiveUpdateFacade;
import com.teamon5.livepick.live.application.service.SellerLiveQueryService;
import com.teamon5.livepick.live.domain.enums.LiveCategory;
import com.teamon5.livepick.live.domain.enums.LiveStatus;
import com.teamon5.livepick.live.domain.enums.SellerLiveSort;
import com.teamon5.livepick.live.domain.model.LiveReadModel;
import com.teamon5.livepick.live.domain.model.LiveReadModel.Product;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class SellerLiveControllerTest {

  private static final UUID SHOP_ID = UUID.randomUUID();
  private static final UUID USER_ID = UUID.randomUUID();
  private static final UUID THUMBNAIL_ID = UUID.fromString("11111111-1111-4111-8111-111111111111");
  private static final UUID HOST_PHOTO_ID = UUID.fromString("77777777-7777-4777-8777-777777777777");
  private static final String CREATE_BODY = """
      {
        "title": "겨울 니트 특가 라이브",
        "description": "신상 니트 5종 소개",
        "category": "FASHION",
        "scheduledStartAt": "2099-12-01T20:00:00+09:00",
        "scheduledEndAt": "2099-12-01T21:00:00+09:00",
        "thumbnailMediaId": "11111111-1111-4111-8111-111111111111",
        "hosts": [
          { "nickname": "유진", "profileMediaId": "77777777-7777-4777-8777-777777777777" },
          { "nickname": "민수" }
        ],
        "hashtags": ["니트"],
        "products": [{
          "productId": "22222222-2222-4222-8222-222222222222",
          "productOptionId": "33333333-3333-4333-8333-333333333333"
        }],
        "couponIds": []
      }
      """;

  private final SellerLiveQueryService service = mock(SellerLiveQueryService.class);
  private final LiveCreateFacade liveCreateFacade = mock(LiveCreateFacade.class);
  private final LiveCancelFacade liveCancelFacade = mock(LiveCancelFacade.class);
  private final MockMvc mockMvc = MockMvcBuilders
      .standaloneSetup(new SellerLiveController(service, liveCreateFacade,
          mock(LiveUpdateFacade.class), liveCancelFacade)).setCustomArgumentResolvers(new CurrentUserArgumentResolver())
        .setControllerAdvice(new GlobalExceptionHandler()).build();

  @Test
  void 판매자가_방송을_취소하면_200과_취소_상태를_응답한다() throws Exception {
    UUID liveId = UUID.randomUUID();
    LocalDateTime canceledAt = LocalDateTime.of(2099, 11, 30, 19, 0);
    when(liveCancelFacade.cancel(SHOP_ID, liveId, USER_ID)).thenReturn(
        new LiveCancelResult(liveId, LiveStatus.CANCELED, canceledAt));

    mockMvc.perform(post("/api/v1/seller/shops/{shopId}/lives/{liveId}/cancellations",
            SHOP_ID, liveId)
        .header("X-Account-Id", USER_ID))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.liveId").value(liveId.toString()))
        .andExpect(jsonPath("$.data.status").value("CANCELED"));
  }

  @Test
  void 라이브를_생성하면_201과_방송_정보를_응답하고_송출_정보는_응답하지_않는다() throws Exception {
    UUID liveId = UUID.randomUUID();
    LocalDateTime start = LocalDateTime.of(2099, 12, 1, 20, 0);
    when(liveCreateFacade.create(any())).thenReturn(new LiveCreateResult(liveId,
        LiveStatus.CREATED, start, start.plusMinutes(10)));

    mockMvc.perform(createRequest(CREATE_BODY).header("X-Account-Id", USER_ID))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.data.liveId").value(liveId.toString()))
        .andExpect(jsonPath("$.data.status").value("CREATED"))
        .andExpect(jsonPath("$.data.streamKey").doesNotExist())
        .andExpect(jsonPath("$.data.ingestUrl").doesNotExist());

    ArgumentCaptor<LiveCreateCommand> captor = ArgumentCaptor.forClass(LiveCreateCommand.class);
    verify(liveCreateFacade).create(captor.capture());
    LiveCreateCommand command = captor.getValue();
    assertThat(command.shopId()).isEqualTo(SHOP_ID);
    assertThat(command.userId()).isEqualTo(USER_ID);
    assertThat(command.scheduledStartAt()).isEqualTo(start);
    assertThat(command.products()).hasSize(1);
    assertThat(command.couponIds()).isEmpty();
    assertThat(command.thumbnailMediaId()).isEqualTo(THUMBNAIL_ID);
    assertThat(command.hosts()).extracting(LiveCreateCommand.Host::profileMediaId)
        .containsExactly(HOST_PHOTO_ID, null);
  }

  @Test
  void 썸네일_mediaId가_없으면_400() throws Exception {
    String body = CREATE_BODY.replace(
        "\"thumbnailMediaId\": \"11111111-1111-4111-8111-111111111111\",", "");

    mockMvc.perform(createRequest(body).header("X-Account-Id", USER_ID))
        .andExpect(status().isBadRequest());
    verifyNoInteractions(liveCreateFacade);
  }

  @Test
  void 제목이_20자를_넘으면_400() throws Exception {
    mockMvc.perform(createRequest(CREATE_BODY.replace("겨울 니트 특가 라이브", "가".repeat(21)))
            .header("X-Account-Id", USER_ID))
        .andExpect(status().isBadRequest());
    verifyNoInteractions(liveCreateFacade);
  }

  @Test
  void 상품이_없으면_400() throws Exception {
    String body = CREATE_BODY.replaceAll("(?s)\"products\": \\[.*?\\]", "\"products\": []");

    mockMvc.perform(createRequest(body).header("X-Account-Id", USER_ID))
        .andExpect(status().isBadRequest());
    verifyNoInteractions(liveCreateFacade);
  }

  @Test
  void X_Account_Id_헤더가_없으면_401() throws Exception {
    mockMvc.perform(createRequest(CREATE_BODY))
        .andExpect(status().isUnauthorized());
    verifyNoInteractions(liveCreateFacade);
  }

  @Test
  void 경로와_쿼리를_조회_조건으로_바꾸고_목록을_PageResult로_응답한다() throws Exception {
    when(service.search(any())).thenReturn(PageResult.of(List.of(runningLive()), 0, 10, 1));

    mockMvc.perform(get("/api/v1/seller/shops/{shopId}/lives", SHOP_ID)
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
    verify(service).search(captor.capture());
    assertThat(captor.getValue()).isEqualTo(new SellerLiveSearchCondition(SHOP_ID,
        List.of(LiveStatus.RUNNING, LiveStatus.PAUSED), LiveCategory.FASHION, "니트",
        SellerLiveSort.SCHEDULED, 0, 10));
  }

  @Test
  void 라이브_상세를_조회하면_200과_미리보기_주소를_응답한다() throws Exception {
    UUID liveId = UUID.randomUUID();
    String previewUrl = "https://playback.livepick/preview/hls/" + liveId + ".m3u8";
    when(service.getDetail(SHOP_ID, liveId))
        .thenReturn(new SellerLiveDetailResult(runningLive(), previewUrl));

    mockMvc.perform(get("/api/v1/seller/shops/{shopId}/lives/{liveId}", SHOP_ID, liveId))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.title").value("겨울 니트"))
        .andExpect(jsonPath("$.data.viewerCount").value(0))
        .andExpect(jsonPath("$.data.reservationCount").value(0))
        .andExpect(jsonPath("$.data.products[0].productName").value("코튼 자켓"))
        .andExpect(jsonPath("$.data.previewPlaybackUrl").value(previewUrl));
  }

  @Test
  void 라이브_상세_조회에서_liveId가_UUID_형식이_아니면_400() throws Exception {
    mockMvc.perform(get("/api/v1/seller/shops/{shopId}/lives/{liveId}", SHOP_ID, "not-a-uuid"))
        .andExpect(status().isBadRequest());
    verifyNoInteractions(service);
  }

  @Test
  void 상태별_개수를_탭_단위로_합쳐_응답한다() throws Exception {
    when(service.countByStatus(any())).thenReturn(Map.of(LiveStatus.RUNNING, 2L,
        LiveStatus.PAUSED, 1L, LiveStatus.CREATED, 4L, LiveStatus.CANCELED, 1L));

    mockMvc.perform(get("/api/v1/seller/shops/{shopId}/lives/status-counts", SHOP_ID)
            .param("category", "BEAUTY"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.all").value(8))
        .andExpect(jsonPath("$.data.live").value(3))
        .andExpect(jsonPath("$.data.waiting").value(4))
        .andExpect(jsonPath("$.data.ended").value(0))
        .andExpect(jsonPath("$.data.canceled").value(1));

    verify(service).countByStatus(
        new SellerLiveStatusCountCondition(SHOP_ID, LiveCategory.BEAUTY, null));
  }

  @Test
  void 상태별_개수_조회에서_shopId가_UUID_형식이_아니면_400() throws Exception {
    mockMvc.perform(get("/api/v1/seller/shops/{shopId}/lives/status-counts", "not-a-uuid"))
        .andExpect(status().isBadRequest());
    verifyNoInteractions(service);
  }

  @Test
  void 페이지_크기가_50을_넘으면_400() throws Exception {
    mockMvc.perform(get("/api/v1/seller/shops/{shopId}/lives", SHOP_ID)
            .param("size", "51"))
        .andExpect(status().isBadRequest());
    verifyNoInteractions(service);
  }

  @Test
  void shopId가_UUID_형식이_아니면_400() throws Exception {
    mockMvc.perform(get("/api/v1/seller/shops/{shopId}/lives", "not-a-uuid"))
        .andExpect(status().isBadRequest());
    verifyNoInteractions(service);
  }

  private MockHttpServletRequestBuilder createRequest(String body) {
    return post("/api/v1/seller/shops/{shopId}/lives", SHOP_ID)
        .contentType(MediaType.APPLICATION_JSON)
        .content(body);
  }

  private LiveReadModel runningLive() {
    Instant now = Instant.parse("2026-12-01T11:00:00Z");
    List<Product> products = List.of(
        new Product(UUID.randomUUID(), UUID.randomUUID(), "니트 가디건", "M", null, 39000L, 0,
            39000L, 2),
        new Product(UUID.randomUUID(), UUID.randomUUID(), "코튼 자켓", "L", null, 59000L, 0,
            59000L, 1));
    return new LiveReadModel(UUID.randomUUID(), LiveStatus.RUNNING, null, null, "겨울 니트",
        null, null, LiveCategory.FASHION, List.of(), now,
        now.plusSeconds(3600), now.plusSeconds(600), now, null, null, null, List.of(), products,
        List.of(), false, true, null, null, null, null, null, 0L, 0L, false, 0L, null, now, now);
  }
}
