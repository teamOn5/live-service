package com.teamon5.livepick.live.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.msa.common.core.error.BusinessException;
import com.teamon5.livepick.live.application.dto.LiveCreateCommand;
import com.teamon5.livepick.live.application.dto.LiveCreateCommand.Host;
import com.teamon5.livepick.live.domain.enums.LiveCategory;
import com.teamon5.livepick.live.domain.enums.LiveStatus;
import com.teamon5.livepick.live.domain.exception.LiveErrorCode;
import com.teamon5.livepick.live.domain.model.Live;
import com.teamon5.livepick.live.domain.repository.LiveRepository;
import com.teamon5.livepick.liveproduct.application.dto.LiveProductCommand;
import com.teamon5.livepick.media.application.dto.ImageUpload;
import java.io.ByteArrayInputStream;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class LiveCommandServiceImplTest {

  private static final UUID SHOP_ID = UUID.randomUUID();
  private static final LocalDateTime START = LocalDateTime.of(2099, 12, 1, 20, 0);
  private static final Long THUMBNAIL_MEDIA_ID = 1L;
  private static final List<Long> HOST_MEDIA_IDS = List.of(2L);

  private final LiveRepository liveRepository = mock(LiveRepository.class);
  private final LiveCommandService service = new LiveCommandServiceImpl(liveRepository);

  @Test
  void 생성하면_미디어_내부_ID로_방송과_해시태그와_호스트를_저장한다() {
    Live live = service.create(command(), THUMBNAIL_MEDIA_ID, HOST_MEDIA_IDS);

    assertThat(live.getShopId()).isEqualTo(SHOP_ID);
    assertThat(live.getStatus()).isEqualTo(LiveStatus.CREATED);
    assertThat(live.getThumbnailMediaId()).isEqualTo(1L);
    assertThat(live.getHashtags()).hasSize(2);
    assertThat(live.getHosts()).extracting("imageMediaId").containsExactly(2L, null);
    assertThat(live.getHosts()).extracting("displayOrder").containsExactly(0, 1);
    verify(liveRepository).save(live);
  }

  @Test
  void 생성_가능한지_검사만_하고_저장하지_않는다() {
    service.validateCreatable(command());

    verify(liveRepository, never()).save(any());
  }

  @Test
  void 제목이_규칙에_맞지_않으면_일정을_조회하기_전에_400() {
    LiveCreateCommand command = new LiveCreateCommand(SHOP_ID, UUID.randomUUID(),
        "스무 자를 넘는 아주 긴 라이브 제목입니다", null, LiveCategory.FASHION, image(),
        List.of(new Host("유진", null)), List.of(), List.of(), START, START.plusHours(1),
        List.of(new LiveProductCommand(UUID.randomUUID(), UUID.randomUUID())), List.of());

    assertThatThrownBy(() -> service.validateCreatable(command))
        .isInstanceOf(BusinessException.class)
        .extracting("errorCode").isEqualTo(LiveErrorCode.INVALID_LIVE_TITLE);
    verify(liveRepository, never()).countByShopIdAndStatus(any(), any());
  }

  @Test
  void 같은_시간대에_진행_예정이거나_진행중인_라이브가_있으면_409() {
    when(liveRepository.existsOverlappingSchedule(eq(SHOP_ID), anyCollection(), eq(START),
        eq(START.plusHours(1)))).thenReturn(true);

    assertThatThrownBy(() -> service.validateCreatable(command()))
        .isInstanceOf(BusinessException.class)
        .extracting("errorCode").isEqualTo(LiveErrorCode.LIVE_SCHEDULE_OVERLAPPED);
    verify(liveRepository, never()).save(any());
  }

  @Test
  void 예정된_라이브가_이미_3개면_409() {
    when(liveRepository.countByShopIdAndStatus(SHOP_ID, LiveStatus.CREATED)).thenReturn(3L);

    assertThatThrownBy(() -> service.validateCreatable(command()))
        .isInstanceOf(BusinessException.class)
        .extracting("errorCode").isEqualTo(LiveErrorCode.SCHEDULED_LIVE_LIMIT_EXCEEDED);
    verify(liveRepository, never()).save(any());
  }

  @Test
  void 같은_날_취소되지_않은_라이브가_이미_2개면_409() {
    LocalDateTime dayStart = START.toLocalDate().atStartOfDay();
    when(liveRepository.countByScheduledStartBetween(SHOP_ID, LiveStatus.CANCELED, dayStart,
        dayStart.plusDays(1))).thenReturn(2L);

    assertThatThrownBy(() -> service.validateCreatable(command()))
        .isInstanceOf(BusinessException.class)
        .extracting("errorCode").isEqualTo(LiveErrorCode.DAILY_LIVE_LIMIT_EXCEEDED);
    verify(liveRepository, never()).save(any());
  }

  private LiveCreateCommand command() {
    return new LiveCreateCommand(SHOP_ID, UUID.randomUUID(), "겨울 니트", null,
        LiveCategory.FASHION, image(),
        List.of(new Host("유진", 0), new Host("민수", null)), List.of(image()),
        List.of("니트", "겨울"), START, START.plusHours(1),
        List.of(new LiveProductCommand(UUID.randomUUID(), UUID.randomUUID())), List.of());
  }

  private ImageUpload image() {
    return new ImageUpload("image.png", "image/png", 100L,
        () -> new ByteArrayInputStream(new byte[0]));
  }
}
