package com.teamon5.livepick.live.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.msa.common.core.error.BusinessException;
import com.teamon5.livepick.live.application.dto.LiveCreateCommand;
import com.teamon5.livepick.live.application.dto.LiveCreateCommand.Host;
import com.teamon5.livepick.live.domain.enums.LiveCategory;
import com.teamon5.livepick.live.domain.enums.LiveCancelReason;
import com.teamon5.livepick.live.domain.enums.LiveEndReason;
import com.teamon5.livepick.live.domain.enums.LiveStatus;
import com.teamon5.livepick.live.domain.exception.LiveErrorCode;
import com.teamon5.livepick.live.domain.model.Live;
import com.teamon5.livepick.live.domain.repository.LiveOutboxRepository;
import com.teamon5.livepick.live.domain.repository.LiveRepository;
import com.teamon5.livepick.liveproduct.application.dto.LiveProductCommand;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.dao.OptimisticLockingFailureException;

class LiveCommandServiceImplTest {

  private static final UUID SHOP_ID = UUID.randomUUID();
  private static final LocalDateTime START = LocalDateTime.of(2099, 12, 1, 20, 0);
  private static final Long THUMBNAIL_MEDIA_ID = 1L;
  private static final List<Long> HOST_MEDIA_IDS = Arrays.asList(2L, null);

  private final LiveRepository liveRepository = mock(LiveRepository.class);
  private final LiveOutboxRepository liveOutboxRepository = mock(LiveOutboxRepository.class);
  private final LiveCommandService service =
      new LiveCommandServiceImpl(liveRepository, liveOutboxRepository);

  @Test
  void 방송_대기_라이브를_판매자가_취소하면_판매자_취소로_기록되고_저장한다() {
    Live live = waitingLive();
    when(liveRepository.findByLiveUuid(live.getLiveUuid())).thenReturn(Optional.of(live));

    Live canceled = service.cancelBySeller(SHOP_ID, live.getLiveUuid(), UUID.randomUUID());

    assertThat(canceled.getStatus()).isEqualTo(LiveStatus.CANCELED);
    assertThat(canceled.getCancelReason()).isEqualTo(LiveCancelReason.SELLER_CANCELED);
    verify(liveRepository).save(live);
    verify(liveOutboxRepository).save(any());
  }

  @Test
  void 다른_쇼핑몰의_라이브는_취소하지_않고_없는_라이브로_404를_낸다() {
    Live live = waitingLive();
    when(liveRepository.findByLiveUuid(live.getLiveUuid())).thenReturn(Optional.of(live));

    assertThatThrownBy(() -> service.cancelBySeller(UUID.randomUUID(), live.getLiveUuid(),
        UUID.randomUUID()))
        .isInstanceOf(BusinessException.class)
        .extracting("errorCode")
        .isEqualTo(LiveErrorCode.LIVE_NOT_FOUND);
    verify(liveRepository, never()).save(any());
  }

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
        "스무 자를 넘는 아주 긴 라이브 제목입니다", null, LiveCategory.FASHION, UUID.randomUUID(),
        List.of(new Host("유진", null)), List.of(), START, START.plusHours(1),
        List.of(new LiveProductCommand(UUID.randomUUID(), UUID.randomUUID())), List.of());

    assertThatThrownBy(() -> service.validateCreatable(command))
        .isInstanceOf(BusinessException.class)
        .extracting("errorCode").isEqualTo(LiveErrorCode.INVALID_LIVE_TITLE);
    verify(liveRepository, never()).countByShopIdAndStatusIn(any(), any());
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
    when(liveRepository.countByShopIdAndStatusIn(SHOP_ID, List.of(LiveStatus.CREATED,
        LiveStatus.READY))).thenReturn(3L);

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

  @Test
  void 방송_대기_라이브를_준비됨으로_바꾼다() {
    Live live = waitingLive();
    when(liveRepository.findByLiveUuid(live.getLiveUuid())).thenReturn(Optional.of(live));

    service.ready(live.getLiveUuid());

    assertThat(live.getStatus()).isEqualTo(LiveStatus.READY);
    verify(liveRepository).save(live);
  }

  @Test
  void 준비됨_라이브를_방송_시작하면_방송_중이_된다() {
    Live live = waitingLive();
    live.ready(START.minusMinutes(1));
    when(liveRepository.findByLiveUuid(live.getLiveUuid())).thenReturn(Optional.of(live));

    service.start(live.getLiveUuid());

    assertThat(live.getStatus()).isEqualTo(LiveStatus.RUNNING);
    assertThat(live.getStartedAt()).isNotNull();
    verify(liveRepository).save(live);
  }

  @Test
  void 방송_중인_라이브를_일시_정지한다() {
    Live live = runningLive();
    when(liveRepository.findByLiveUuid(live.getLiveUuid())).thenReturn(Optional.of(live));

    service.pause(live.getLiveUuid());

    assertThat(live.getStatus()).isEqualTo(LiveStatus.PAUSED);
    verify(liveRepository).save(live);
  }

  @Test
  void 일시_정지된_라이브를_다시_방송_중으로_바꾼다() {
    Live live = runningLive();
    live.pause(START);
    when(liveRepository.findByLiveUuid(live.getLiveUuid())).thenReturn(Optional.of(live));

    service.resume(live.getLiveUuid());

    assertThat(live.getStatus()).isEqualTo(LiveStatus.RUNNING);
    verify(liveRepository).save(live);
  }

  @Test
  void 송출_끊김으로_종료하면_종료_사유가_DISCONNECTED다() {
    Live live = runningLive();
    when(liveRepository.findByLiveUuid(live.getLiveUuid())).thenReturn(Optional.of(live));

    service.endByDisconnect(live.getLiveUuid());

    assertThat(live.getStatus()).isEqualTo(LiveStatus.TERMINATED);
    assertThat(live.getEndReason()).isEqualTo(LiveEndReason.DISCONNECTED);
    assertThat(live.getEndedBy()).isNull();
    verify(liveRepository).save(live);
  }

  @Test
  void 허용되지_않은_상태에서_전이하면_저장하지_않고_409() {
    Live live = runningLive();
    when(liveRepository.findByLiveUuid(live.getLiveUuid())).thenReturn(Optional.of(live));

    assertThatThrownBy(() -> service.resume(live.getLiveUuid()))
        .isInstanceOf(BusinessException.class)
        .extracting("errorCode").isEqualTo(LiveErrorCode.INVALID_LIVE_STATUS_TRANSITION);
    verify(liveRepository, never()).save(any());
  }

  @Test
  void 저장할_때_버전이_충돌하면_409() {
    Live live = runningLive();
    when(liveRepository.findByLiveUuid(live.getLiveUuid())).thenReturn(Optional.of(live));
    doThrow(new OptimisticLockingFailureException("conflict")).when(liveRepository).save(live);

    assertThatThrownBy(() -> service.pause(live.getLiveUuid()))
        .isInstanceOf(BusinessException.class)
        .extracting("errorCode").isEqualTo(LiveErrorCode.INVALID_LIVE_STATUS_TRANSITION);
  }

  @Test
  void 상태를_바꿀_라이브가_없으면_404() {
    UUID liveUuid = UUID.randomUUID();
    when(liveRepository.findByLiveUuid(liveUuid)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> service.pause(liveUuid))
        .isInstanceOf(BusinessException.class)
        .extracting("errorCode").isEqualTo(LiveErrorCode.LIVE_NOT_FOUND);
  }

  @Test
  void 예정_종료가_지난_방송은_시간_종료_사유로_종료하고_저장한다() {
    Live live = runningLive();
    when(liveRepository.findByLiveUuid(live.getLiveUuid())).thenReturn(Optional.of(live));

    service.endByScheduledTime(live.getLiveUuid());

    assertThat(live.getStatus()).isEqualTo(LiveStatus.TERMINATED);
    assertThat(live.getEndReason()).isEqualTo(LiveEndReason.TIME_LIMIT);
    verify(liveRepository).save(live);
    verify(liveOutboxRepository).save(any());
  }

  @Test
  void 시작_허용_시간이_지난_대기_방송은_미시작_사유로_취소하고_저장한다() {
    Live live = waitingLive();
    when(liveRepository.findByLiveUuid(live.getLiveUuid())).thenReturn(Optional.of(live));

    service.cancelNotStarted(live.getLiveUuid());

    assertThat(live.getStatus()).isEqualTo(LiveStatus.CANCELED);
    assertThat(live.getCancelReason()).isEqualTo(LiveCancelReason.NOT_STARTED_IN_TIME);
    verify(liveRepository).save(live);
    verify(liveOutboxRepository).save(any());
  }

  private Live waitingLive() {
    return Live.create(SHOP_ID, UUID.randomUUID(), LiveCategory.FASHION, 1L, "겨울 니트",
        null, START, START.plusHours(1), START.minusHours(1));
  }

  private Live runningLive() {
    Live live = Live.create(SHOP_ID, UUID.randomUUID(), LiveCategory.FASHION, 1L, "겨울 니트",
        null, START, START.plusHours(1), START.minusHours(1));
    live.start(START);
    return live;
  }

  private LiveCreateCommand command() {
    return new LiveCreateCommand(SHOP_ID, UUID.randomUUID(), "겨울 니트", null,
        LiveCategory.FASHION, UUID.randomUUID(),
        List.of(new Host("유진", UUID.randomUUID()), new Host("민수", null)),
        List.of("니트", "겨울"), START, START.plusHours(1),
        List.of(new LiveProductCommand(UUID.randomUUID(), UUID.randomUUID())), List.of());
  }
}
