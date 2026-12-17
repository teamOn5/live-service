package com.teamon5.livepick.livestream.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.msa.common.core.error.BusinessException;
import com.msa.common.core.error.CommonErrorCode;
import com.teamon5.livepick.live.application.dto.ShopLiveResult;
import com.teamon5.livepick.live.application.service.LiveCommandService;
import com.teamon5.livepick.live.application.service.LiveQueryService;
import com.teamon5.livepick.live.application.service.ShopPermissionService;
import com.teamon5.livepick.live.domain.enums.LiveStatus;
import com.teamon5.livepick.live.domain.exception.LiveErrorCode;
import com.teamon5.livepick.livestream.application.dto.LivePreflightResult;
import com.teamon5.livepick.livestream.domain.enums.PreflightBlockedReason;
import com.teamon5.livepick.livestream.domain.exception.LiveStreamErrorCode;
import com.teamon5.livepick.livestream.domain.model.LiveStream;
import com.teamon5.livepick.livestream.domain.repository.IngestConnectionRepository;
import com.teamon5.livepick.livestream.domain.repository.LiveStreamRepository;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class LiveStreamServiceImplTest {

  private static final LocalDateTime FUTURE = LocalDateTime.of(2099, 12, 1, 20, 0);
  private static final LocalDateTime PAST = LocalDateTime.of(2000, 1, 1, 20, 0);
  private static final String TOKEN = "callback-token";
  private static final UUID SHOP_ID = UUID.randomUUID();
  private static final UUID USER_ID = UUID.randomUUID();

  private final LiveStreamRepository repository = mock(LiveStreamRepository.class);
  private final IngestConnectionRepository connections = mock(IngestConnectionRepository.class);
  private final LiveQueryService liveQueryService = mock(LiveQueryService.class);
  private final LiveCommandService liveCommandService = mock(LiveCommandService.class);
  private final ShopPermissionService shopPermissionService = mock(ShopPermissionService.class);
  private final LiveStreamService service = new LiveStreamServiceImpl(repository, connections,
      new LiveStreamProperties("rtmps://ingest/live", "https://play/hls",
          "https://play/preview/hls", "rtmp://relay/show", TOKEN),
      liveQueryService, liveCommandService, org.mockito.Mockito.mock(com.teamon5.livepick.live.application.service.LiveReadSyncService.class), shopPermissionService);

  @Test
  void 송출_키를_발급하고_설정된_송출_주소와_함께_저장한다() {
    UUID liveUuid = UUID.randomUUID();

    service.create(liveUuid);

    LiveStream saved = savedStreams().get(0);
    assertThat(saved.getLiveUuid()).isEqualTo(liveUuid);
    assertThat(saved.getStreamKey()).startsWith("sk_").hasSize(35);
    assertThat(saved.getIngestUrl()).isEqualTo("rtmps://ingest/live");
  }

  @Test
  void 재생_주소는_송출_키가_아닌_방송_ID로_만든다() {
    UUID liveUuid = UUID.randomUUID();

    service.create(liveUuid);

    LiveStream saved = savedStreams().get(0);
    assertThat(saved.getPlaybackUrl()).isEqualTo("https://play/hls/" + liveUuid + ".m3u8")
        .doesNotContain(saved.getStreamKey());
  }

  @Test
  void 방송마다_다른_송출_키를_발급한다() {
    service.create(UUID.randomUUID());
    service.create(UUID.randomUUID());

    List<LiveStream> saved = savedStreams();
    assertThat(saved.get(0).getStreamKey()).isNotEqualTo(saved.get(1).getStreamKey());
  }

  @Test
  void 사전_점검은_송출_키와_송출_주소를_돌려준다() {
    UUID liveUuid = givenStream(false);

    LivePreflightResult result = service.preflight(live(liveUuid, LiveStatus.CREATED, FUTURE));

    assertThat(result.liveId()).isEqualTo(liveUuid);
    assertThat(result.streamKey()).isEqualTo("sk_abc");
    assertThat(result.ingestUrl()).isEqualTo("rtmps://ingest/live");
  }

  @Test
  void 방송_시작_전이면_송출이_연결되지_않아도_미리보기_주소를_주지만_시작할_수_없다() {
    UUID liveUuid = givenStream(false);

    LivePreflightResult result = service.preflight(live(liveUuid, LiveStatus.CREATED, PAST));

    assertThat(result.ingestConnected()).isFalse();
    assertThat(result.previewPlaybackUrl())
        .isEqualTo("https://play/preview/hls/" + liveUuid + ".m3u8");
    assertThat(result.canStart()).isFalse();
    assertThat(result.blockedReason()).isEqualTo(PreflightBlockedReason.INGEST_NOT_CONNECTED);
  }

  @Test
  void 방송_시작_뒤에는_송출이_연결됐을_때만_미리보기_주소를_준다() {
    UUID disconnected = givenStream(false);
    UUID connected = givenStream(true);

    assertThat(service.preflight(live(disconnected, LiveStatus.PAUSED, PAST))
        .previewPlaybackUrl()).isNull();
    assertThat(service.preflight(live(connected, LiveStatus.RUNNING, PAST))
        .previewPlaybackUrl()).isEqualTo("https://play/preview/hls/" + connected + ".m3u8");
  }

  @Test
  void 예정_시각_전이어도_송출이_연결되면_미리보기_주소를_준다() {
    UUID liveUuid = givenStream(true);

    LivePreflightResult result = service.preflight(live(liveUuid, LiveStatus.CREATED, FUTURE));

    assertThat(result.ingestConnected()).isTrue();
    assertThat(result.previewPlaybackUrl())
        .isEqualTo("https://play/preview/hls/" + liveUuid + ".m3u8");
    assertThat(result.canStart()).isFalse();
    assertThat(result.blockedReason()).isEqualTo(PreflightBlockedReason.BEFORE_SCHEDULED_START);
  }

  @Test
  void 쇼핑몰이_정지됐으면_다른_조건보다_먼저_SHOP_SUSPENDED로_막는다() {
    UUID liveUuid = givenStream(true);

    LivePreflightResult result = service.preflight(
        new ShopLiveResult(liveUuid, SHOP_ID, LiveStatus.CREATED, PAST, true));

    assertThat(result.canStart()).isFalse();
    assertThat(result.blockedReason()).isEqualTo(PreflightBlockedReason.SHOP_SUSPENDED);
  }

  @Test
  void 예정_시각이_지났고_송출이_연결된_방송_대기_라이브면_시작할_수_있다() {
    UUID liveUuid = givenStream(true);

    LivePreflightResult result = service.preflight(live(liveUuid, LiveStatus.CREATED, PAST));

    assertThat(result.canStart()).isTrue();
    assertThat(result.blockedReason()).isNull();
  }

  @Test
  void 방송_대기가_아닌_라이브는_시작할_수_없다() {
    UUID liveUuid = givenStream(true);

    LivePreflightResult result = service.preflight(live(liveUuid, LiveStatus.RUNNING, PAST));

    assertThat(result.canStart()).isFalse();
  }

  @Test
  void 종료되거나_취소된_라이브는_사전_점검을_할_수_없다() {
    for (LiveStatus status : List.of(LiveStatus.TERMINATED, LiveStatus.CANCELED)) {
      UUID liveUuid = UUID.randomUUID();

      assertThatThrownBy(() -> service.preflight(live(liveUuid, status, PAST)))
          .as(status.name())
          .isInstanceOf(BusinessException.class)
          .extracting("errorCode").isEqualTo(LiveStreamErrorCode.LIVE_NOT_PUBLISHABLE);
    }
    verifyNoInteractions(repository, connections);
  }

  @Test
  void 사전_점검에서_송출_정보가_없으면_404() {
    UUID liveUuid = UUID.randomUUID();
    when(repository.findByLiveUuid(liveUuid)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> service.preflight(live(liveUuid, LiveStatus.CREATED, FUTURE)))
        .isInstanceOf(BusinessException.class)
        .extracting("errorCode").isEqualTo(LiveStreamErrorCode.STREAM_KEY_NOT_FOUND);
  }

  @Test
  void 방송_대기_라이브의_송출이_시작되면_연결됨으로_기록하고_중계_주소를_돌려준다() {
    UUID liveUuid = givenKey(LiveStatus.CREATED);

    assertThat(service.authorizePublish(TOKEN, "sk_abc"))
        .isEqualTo("rtmp://relay/show/" + liveUuid);
    verify(connections).connect(liveUuid);
    verifyNoInteractions(liveCommandService);
  }

  @Test
  void 처음_송출되면_송출_점검_시각을_저장한다() {
    UUID liveUuid = givenKey(LiveStatus.CREATED);

    service.authorizePublish(TOKEN, "sk_abc");

    ArgumentCaptor<LiveStream> captor = ArgumentCaptor.forClass(LiveStream.class);
    verify(repository).save(captor.capture());
    assertThat(captor.getValue().getLiveUuid()).isEqualTo(liveUuid);
    assertThat(captor.getValue().getIngestCheckedAt()).isNotNull();
  }

  @Test
  void 이미_점검된_송출이면_점검_시각을_다시_저장하지_않는다() {
    UUID liveUuid = UUID.randomUUID();
    when(repository.findByStreamKey("sk_abc"))
        .thenReturn(Optional.of(stream(liveUuid, PAST)));
    when(liveQueryService.getStatus(liveUuid)).thenReturn(LiveStatus.CREATED);
    when(liveQueryService.getShopLive(liveUuid))
        .thenReturn(new ShopLiveResult(liveUuid, SHOP_ID, LiveStatus.CREATED, FUTURE, false));

    service.authorizePublish(TOKEN, "sk_abc");

    verify(repository, never()).save(any());
    verify(connections).connect(liveUuid);
  }

  @Test
  void 송출이_허용되면_송출_점검_완료를_10분_동안_기록한다() {
    UUID liveUuid = givenKey(LiveStatus.CREATED);

    service.authorizePublish(TOKEN, "sk_abc");

    verify(connections).markChecked(liveUuid);
  }

  @Test
  void 송출이_이어지는_동안_점검_완료_기록을_갱신한다() {
    UUID liveUuid = givenKey(LiveStatus.RUNNING);

    service.keepPublish(TOKEN, "sk_abc");

    verify(connections).markChecked(liveUuid);
  }

  @Test
  void 쇼핑몰이_정지됐으면_송출_점검_완료를_기록하지_않는다() {
    UUID liveUuid = givenKey(LiveStatus.CREATED);
    when(liveQueryService.getShopLive(liveUuid))
        .thenReturn(new ShopLiveResult(liveUuid, SHOP_ID, LiveStatus.CREATED, FUTURE, true));

    service.authorizePublish(TOKEN, "sk_abc");

    verify(connections).connect(liveUuid);
    verify(connections, never()).markChecked(any());
  }

  @Test
  void 점검이_살아_있는_예정_라이브만_예정_시각이_지나면_준비됨으로_바꾼다() {
    LocalDateTime now = LocalDateTime.of(2026, 12, 5, 20, 0);
    UUID checked = UUID.randomUUID();
    UUID unchecked = UUID.randomUUID();
    when(liveQueryService.findCreatedLiveUuidsScheduledBefore(now))
        .thenReturn(List.of(checked, unchecked));
    when(connections.isChecked(checked)).thenReturn(true);
    when(connections.isChecked(unchecked)).thenReturn(false);

    service.markReadyLives(now);

    verify(liveCommandService).ready(checked);
    verify(liveCommandService, never()).ready(unchecked);
  }

  @Test
  void 준비됨_전환이_충돌하면_무시하고_다음_라이브를_처리한다() {
    LocalDateTime now = LocalDateTime.of(2026, 12, 5, 20, 0);
    UUID first = UUID.randomUUID();
    UUID second = UUID.randomUUID();
    when(liveQueryService.findCreatedLiveUuidsScheduledBefore(now))
        .thenReturn(List.of(first, second));
    when(connections.isChecked(first)).thenReturn(true);
    when(connections.isChecked(second)).thenReturn(true);
    doThrow(new BusinessException(LiveErrorCode.INVALID_LIVE_STATUS_TRANSITION))
        .when(liveCommandService).ready(first);

    service.markReadyLives(now);

    verify(liveCommandService).ready(second);
  }

  @Test
  void 방송_준비_라이브도_송출이_연결되면_시작할_수_있다() {
    UUID liveUuid = givenStream(true);

    LivePreflightResult result = service.preflight(live(liveUuid, LiveStatus.READY, PAST));

    assertThat(result.canStart()).isTrue();
    assertThat(result.previewPlaybackUrl()).isNotNull();
  }

  @Test
  void 송출_중_주기_콜백이_오면_연결_기록을_다시_저장해_TTL을_늘린다() {
    UUID liveUuid = givenKey(LiveStatus.RUNNING);

    service.keepPublish(TOKEN, "sk_abc");

    verify(connections).connect(liveUuid);
    verifyNoInteractions(liveCommandService);
  }

  @Test
  void 송출_중에_라이브가_종료되면_주기_콜백을_거절해_송출을_끊는다() {
    givenKey(LiveStatus.TERMINATED);

    assertThatThrownBy(() -> service.keepPublish(TOKEN, "sk_abc"))
        .isInstanceOf(BusinessException.class)
        .extracting("errorCode").isEqualTo(LiveStreamErrorCode.LIVE_NOT_PUBLISHABLE);
    verify(connections, never()).connect(any());
  }

  @Test
  void 일시_정지된_라이브에_다시_송출되면_방송_중으로_되돌린다() {
    UUID liveUuid = givenKey(LiveStatus.PAUSED);

    service.authorizePublish(TOKEN, "sk_abc");

    verify(liveCommandService).resume(liveUuid);
    verify(connections).connect(liveUuid);
  }

  @Test
  void 종료되거나_취소된_라이브는_연결됨으로_기록하지_않고_409() {
    for (LiveStatus status : List.of(LiveStatus.TERMINATED, LiveStatus.CANCELED)) {
      givenKey(status);

      assertThatThrownBy(() -> service.authorizePublish(TOKEN, "sk_abc"))
          .as(status.name())
          .isInstanceOf(BusinessException.class)
          .extracting("errorCode").isEqualTo(LiveStreamErrorCode.LIVE_NOT_PUBLISHABLE);
    }
    verify(connections, never()).connect(any());
  }

  @Test
  void 없는_송출_키면_404() {
    when(repository.findByStreamKey("sk_unknown")).thenReturn(Optional.empty());

    assertThatThrownBy(() -> service.authorizePublish(TOKEN, "sk_unknown"))
        .isInstanceOf(BusinessException.class)
        .extracting("errorCode").isEqualTo(LiveStreamErrorCode.STREAM_KEY_NOT_FOUND);
    verifyNoInteractions(liveQueryService, connections);
  }

  @Test
  void 콜백_토큰이_다르거나_없으면_키를_조회하지_않고_403() {
    for (String token : new String[] {"wrong-token", null}) {
      assertThatThrownBy(() -> service.authorizePublish(token, "sk_abc"))
          .isInstanceOf(BusinessException.class)
          .extracting("errorCode").isEqualTo(CommonErrorCode.FORBIDDEN);
      assertThatThrownBy(() -> service.endPublish(token, "sk_abc"))
          .isInstanceOf(BusinessException.class)
          .extracting("errorCode").isEqualTo(CommonErrorCode.FORBIDDEN);
    }
    verifyNoInteractions(repository, connections);
  }

  @Test
  void 방송_중에_송출이_끊기면_연결_기록을_지우고_일시_정지한다() {
    UUID liveUuid = givenKey(LiveStatus.RUNNING);
    when(connections.increaseDisconnectCount(liveUuid)).thenReturn(1L);

    service.endPublish(TOKEN, "sk_abc");

    verify(connections).disconnect(liveUuid);
    verify(liveCommandService).pause(liveUuid);
    verify(liveCommandService, never()).endByDisconnect(any());
  }

  @Test
  void 방송_중_누적_3번째_끊김이면_종료한다() {
    UUID liveUuid = givenKey(LiveStatus.RUNNING);
    when(connections.increaseDisconnectCount(liveUuid)).thenReturn(3L);

    service.endPublish(TOKEN, "sk_abc");

    verify(liveCommandService).endByDisconnect(liveUuid);
    verify(liveCommandService, never()).pause(any());
  }

  @Test
  void 방송_중이_아니면_끊겨도_연결_기록만_지우고_상태는_그대로_둔다() {
    for (LiveStatus status : List.of(LiveStatus.CREATED, LiveStatus.PAUSED,
        LiveStatus.TERMINATED)) {
      UUID liveUuid = givenKey(status);

      service.endPublish(TOKEN, "sk_abc");

      verify(connections).disconnect(liveUuid);
    }
    verify(connections, never()).increaseDisconnectCount(any());
    verifyNoInteractions(liveCommandService);
  }

  @Test
  void 미리보기는_라이브_쇼핑몰의_관리자면_허용한다() {
    UUID liveUuid = UUID.randomUUID();
    when(liveQueryService.getShopLive(liveUuid))
        .thenReturn(new ShopLiveResult(liveUuid, SHOP_ID, LiveStatus.CREATED, FUTURE, false));

    service.authorizePreview("/preview/hls/" + liveUuid + "-3.ts", USER_ID);

    verify(shopPermissionService).validateWritable(SHOP_ID, USER_ID);
  }

  @Test
  void 미리보기는_쇼핑몰_관리자가_아니면_403() {
    UUID liveUuid = UUID.randomUUID();
    when(liveQueryService.getShopLive(liveUuid))
        .thenReturn(new ShopLiveResult(liveUuid, SHOP_ID, LiveStatus.CREATED, FUTURE, false));
    doThrow(new BusinessException(CommonErrorCode.FORBIDDEN))
        .when(shopPermissionService).validateWritable(SHOP_ID, USER_ID);

    assertThatThrownBy(() -> service.authorizePreview("/preview/hls/" + liveUuid + ".m3u8",
        USER_ID))
        .isInstanceOf(BusinessException.class)
        .extracting("errorCode").isEqualTo(CommonErrorCode.FORBIDDEN);
  }

  @Test
  void 미리보기는_사용자_ID가_없으면_401() {
    assertThatThrownBy(() -> service.authorizePreview("/preview/hls/x.m3u8", null))
        .isInstanceOf(BusinessException.class)
        .extracting("errorCode").isEqualTo(CommonErrorCode.UNAUTHORIZED);
    verifyNoInteractions(liveQueryService, shopPermissionService);
  }

  @Test
  void 미리보기_경로가_잘못됐거나_없는_라이브면_403() {
    UUID missing = UUID.randomUUID();
    when(liveQueryService.getShopLive(missing))
        .thenThrow(new BusinessException(LiveErrorCode.LIVE_NOT_FOUND));

    for (String uri : new String[] {"/preview/hls/not-a-live.m3u8", "/hls/" + missing + ".m3u8",
        "/preview/hls/" + missing + ".m3u8", null}) {
      assertThatThrownBy(() -> service.authorizePreview(uri, USER_ID))
          .as(String.valueOf(uri))
          .isInstanceOf(BusinessException.class)
          .extracting("errorCode").isEqualTo(CommonErrorCode.FORBIDDEN);
    }
    verifyNoInteractions(shopPermissionService);
  }

  private UUID givenStream(boolean connected) {
    UUID liveUuid = UUID.randomUUID();
    when(repository.findByLiveUuid(liveUuid)).thenReturn(Optional.of(stream(liveUuid)));
    when(connections.isConnected(liveUuid)).thenReturn(connected);
    return liveUuid;
  }

  private UUID givenKey(LiveStatus status) {
    UUID liveUuid = UUID.randomUUID();
    when(repository.findByStreamKey("sk_abc")).thenReturn(Optional.of(stream(liveUuid)));
    when(liveQueryService.getStatus(liveUuid)).thenReturn(status);
    when(liveQueryService.getShopLive(liveUuid))
        .thenReturn(new ShopLiveResult(liveUuid, SHOP_ID, status, FUTURE, false));
    return liveUuid;
  }

  private ShopLiveResult live(UUID liveUuid, LiveStatus status, LocalDateTime scheduledStartAt) {
    return new ShopLiveResult(liveUuid, SHOP_ID, status, scheduledStartAt, false);
  }

  private List<LiveStream> savedStreams() {
    ArgumentCaptor<LiveStream> captor = ArgumentCaptor.forClass(LiveStream.class);
    verify(repository, atLeastOnce()).save(captor.capture());
    return captor.getAllValues();
  }

  private LiveStream stream(UUID liveUuid) {
    return stream(liveUuid, null);
  }

  private LiveStream stream(UUID liveUuid, LocalDateTime ingestCheckedAt) {
    return LiveStream.restore(1L, liveUuid, "sk_abc", "rtmps://ingest/live",
        "https://play/hls/" + liveUuid + ".m3u8", null, ingestCheckedAt);
  }
}
