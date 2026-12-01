package com.teamon5.livepick.live.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.msa.common.core.error.BusinessException;
import com.msa.common.core.page.PageResult;
import com.teamon5.livepick.live.application.client.ShopAuthorizationClient;
import com.teamon5.livepick.live.application.dto.SellerLiveSearchCondition;
import com.teamon5.livepick.live.application.dto.SellerLiveStatusCountCondition;
import com.teamon5.livepick.live.domain.enums.LiveStatus;
import com.teamon5.livepick.live.domain.enums.SellerLiveSort;
import com.teamon5.livepick.live.domain.exception.LiveErrorCode;
import com.teamon5.livepick.live.domain.model.LiveReadModel;
import com.teamon5.livepick.live.infrastructure.mongodb.repository.LiveReadQueryRepository;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class SellerLiveQueryServiceImplTest {

  private static final UUID SHOP_ID = UUID.randomUUID();
  private static final UUID USER_ID = UUID.randomUUID();
  private static final SellerLiveSearchCondition CONDITION = new SellerLiveSearchCondition(
      SHOP_ID, List.of(), null, null, SellerLiveSort.LATEST, 0, 20);
  private static final SellerLiveStatusCountCondition COUNT_CONDITION =
      new SellerLiveStatusCountCondition(SHOP_ID, null, null);

  private final ShopAuthorizationClient shopAuthorizationClient =
      mock(ShopAuthorizationClient.class);
  private final LiveReadQueryRepository liveReadQueryRepository =
      mock(LiveReadQueryRepository.class);
  private final SellerLiveQueryService service =
      new SellerLiveQueryServiceImpl(shopAuthorizationClient, liveReadQueryRepository);

  @Test
  void 쇼핑몰_관리자가_아니면_예외() {
    when(shopAuthorizationClient.isShopManager(SHOP_ID, USER_ID)).thenReturn(false);

    assertThatThrownBy(() -> service.search(USER_ID, CONDITION))
        .isInstanceOf(BusinessException.class)
        .extracting("errorCode")
        .isEqualTo(LiveErrorCode.NOT_SHOP_MANAGER);
    verifyNoInteractions(liveReadQueryRepository);
  }

  @Test
  void 쇼핑몰_관리자면_라이브_목록을_조회한다() {
    PageResult<LiveReadModel> lives =
        PageResult.of(List.of(live(LiveStatus.RUNNING), live(LiveStatus.CREATED)), 0, 20, 2);
    when(shopAuthorizationClient.isShopManager(SHOP_ID, USER_ID)).thenReturn(true);
    when(liveReadQueryRepository.findSellerLives(CONDITION)).thenReturn(lives);

    assertThat(service.search(USER_ID, CONDITION)).isEqualTo(lives);
  }

  @Test
  void 상태별_개수_조회도_쇼핑몰_관리자가_아니면_예외() {
    when(shopAuthorizationClient.isShopManager(SHOP_ID, USER_ID)).thenReturn(false);

    assertThatThrownBy(() -> service.countByStatus(USER_ID, COUNT_CONDITION))
        .isInstanceOf(BusinessException.class)
        .extracting("errorCode")
        .isEqualTo(LiveErrorCode.NOT_SHOP_MANAGER);
    verifyNoInteractions(liveReadQueryRepository);
  }

  @Test
  void 상태별_개수를_조회한다() {
    when(shopAuthorizationClient.isShopManager(SHOP_ID, USER_ID)).thenReturn(true);
    when(liveReadQueryRepository.countSellerLivesByStatus(COUNT_CONDITION))
        .thenReturn(Map.of(LiveStatus.RUNNING, 1L));

    assertThat(service.countByStatus(USER_ID, COUNT_CONDITION))
        .containsEntry(LiveStatus.RUNNING, 1L);
  }

  static LiveReadModel live(LiveStatus status) {
    Instant now = Instant.parse("2026-12-01T11:00:00Z");
    return new LiveReadModel(UUID.randomUUID(), status, null, null, "겨울 니트", null, null,
        null, List.of(), now, now.plusSeconds(3600), now.plusSeconds(600), null, null, null,
        null, List.of(), List.of(), List.of(), false, true, null, null, null, null, null, 0L,
        false, 0L, null, now, now);
  }
}
