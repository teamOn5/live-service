package com.teamon5.livepick.live.application.service;

import com.msa.common.core.error.BusinessException;
import com.msa.common.event.EventEnvelope;
import com.msa.common.event.EventJson;
import com.msa.common.event.live.LiveCreatedEvent;
import com.msa.common.event.live.LiveEndedEvent;
import com.msa.common.event.live.LiveProduct;
import com.msa.common.event.live.LiveStartedEvent;
import com.teamon5.livepick.live.application.dto.LiveCreateCommand;
import com.teamon5.livepick.live.application.dto.LiveCreateCommand.Host;
import com.teamon5.livepick.live.application.dto.LiveUpdateCommand;
import com.teamon5.livepick.live.domain.enums.LiveCancelReason;
import com.teamon5.livepick.live.domain.enums.LiveEndReason;
import com.teamon5.livepick.live.domain.enums.LiveStatus;
import com.teamon5.livepick.live.domain.exception.LiveErrorCode;
import com.teamon5.livepick.live.domain.model.Live;
import com.teamon5.livepick.live.domain.model.LiveOutbox;
import com.teamon5.livepick.live.domain.repository.LiveOutboxRepository;
import com.teamon5.livepick.live.domain.repository.LiveRepository;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.stream.IntStream;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class LiveCommandServiceImpl implements LiveCommandService {

  private static final ZoneId LIVE_ZONE = ZoneId.of("Asia/Seoul");
  private static final List<LiveStatus> ACTIVE_STATUSES =
      List.of(LiveStatus.CREATED, LiveStatus.READY, LiveStatus.RUNNING, LiveStatus.PAUSED);
  private static final List<LiveStatus> WAITING_STATUSES =
      List.of(LiveStatus.CREATED, LiveStatus.READY);
  private static final int MAX_SCHEDULED_LIVES = 3;
  private static final int MAX_DAILY_LIVES = 2;

  private final LiveRepository liveRepository;
  private final LiveOutboxRepository liveOutboxRepository;

  // 미디어 ID를 확인하기 전에 호출해서, 생성할 수 없는 요청이면 미디어 조회를 하지 않게 한다.
  // 미디어 ID가 아직 없으므로 미디어 없이 만든 방송으로 도메인 규칙과 일정 규칙을 확인한다.
  @Override
  public void validateCreatable(LiveCreateCommand command) {
    Live live = newLive(command, null, null, LocalDateTime.now(LIVE_ZONE));
    validateNoOverlap(live);
    validateScheduledLimit(live);
    validateDailyLimit(live);
  }

  @Override
  public Live create(LiveCreateCommand command, Long thumbnailMediaId,
      List<Long> hostProfileMediaIds) {
    Live live = newLive(command, thumbnailMediaId, hostProfileMediaIds,
        LocalDateTime.now(LIVE_ZONE));
    liveRepository.save(live);
    return live;
  }

  // 생성 이벤트는 방송 저장과 같은 트랜잭션의 Outbox에 남겨서, 방송이 저장된 경우에만 발행되게 한다.
  @Override
  public void publishCreated(Live live, LiveCreateCommand command) {
    EventEnvelope<LiveCreatedEvent> envelope = EventEnvelope.of(new LiveCreatedEvent(
        live.getLiveUuid(), command.shopId(), command.userId(), command.title(),
        command.description(), null, command.category().name(), command.scheduledStartAt(),
        command.scheduledEndAt(), command.hashtags(),
        command.products().stream()
            .map(product -> new LiveProduct(product.productId(), product.productOptionId()))
            .toList(),
        command.couponIds(),
        live.getHosts().stream()
            .map(host -> new com.msa.common.event.live.LiveHost(host.getName(), host.getDisplayOrder(), null, null))
            .toList()));
    liveOutboxRepository.save(LiveOutbox.created(UUID.fromString(envelope.eventId()),
        live.getLiveUuid(), command.shopId(), EventJson.toJson(envelope),
        envelope.occurredAt().atZone(LIVE_ZONE).toLocalDateTime()));
  }

  // 버전이 다르면 같은 방송을 먼저 수정한 요청이 있었던 것이므로 충돌로 응답한다.
  @Override
  public Live update(LiveUpdateCommand command, Long thumbnailMediaId,
      List<Long> hostProfileMediaIds) {
    Live live = liveRepository.findByLiveUuid(command.liveUuid())
        .filter(found -> found.getShopId().equals(command.shopId()))
        .orElseThrow(() -> new BusinessException(LiveErrorCode.LIVE_NOT_FOUND));
    live.checkEditable(command.version());
    live.update(command.title(), command.description(), command.category(), thumbnailMediaId,
        command.hashtags(), toHostInputs(command.hosts(), hostProfileMediaIds),
        LocalDateTime.now(LIVE_ZONE));
    try {
      liveRepository.save(live);
    } catch (OptimisticLockingFailureException e) {
      throw new BusinessException(LiveErrorCode.LIVE_VERSION_CONFLICT);
    }
    return liveRepository.findByLiveUuid(command.liveUuid())
        .orElseThrow(() -> new BusinessException(LiveErrorCode.LIVE_NOT_FOUND));
  }

  @Override
  public void ready(UUID liveUuid) {
    changeStatus(liveUuid, live -> live.ready(LocalDateTime.now(LIVE_ZONE)));
  }

  @Override
  public void start(UUID liveUuid) {
    publishStarted(changeStatus(liveUuid, live -> live.start(LocalDateTime.now(LIVE_ZONE))));
  }

  @Override
  public void pause(UUID liveUuid) {
    changeStatus(liveUuid, live -> live.pause(LocalDateTime.now(LIVE_ZONE)));
  }

  @Override
  public void resume(UUID liveUuid) {
    changeStatus(liveUuid, live -> live.resume(LocalDateTime.now(LIVE_ZONE)));
  }

  @Override
  public void endByDisconnect(UUID liveUuid) {
    publishEnded(changeStatus(liveUuid,
        live -> live.end(LocalDateTime.now(LIVE_ZONE), LiveEndReason.DISCONNECTED, null)));
  }

  @Override
  public Live endBySeller(UUID liveUuid, UUID userId) {
    Live live = changeStatus(liveUuid,
        found -> found.end(LocalDateTime.now(LIVE_ZONE), LiveEndReason.SELLER_ENDED, userId));
    publishEnded(live);
    return live;
  }

  // 시작·종료 이벤트는 상태 변경과 같은 트랜잭션의 Outbox에 남긴다. 읽기 모델은 이 값으로 갱신된다.
  // 일시정지·재개는 공통 이벤트가 없어서 읽기 모델에 반영하지 않는다. 재생 주소는 RUNNING과 PAUSED 모두에서 유효하다.
  private void publishStarted(Live live) {
    EventEnvelope<LiveStartedEvent> envelope = EventEnvelope.of(new LiveStartedEvent(
        live.getLiveUuid(), live.getShopId(), null, live.getTitle(), null, null,
        live.getStartedAt(), live.getScheduledEndAt()));
    liveOutboxRepository.save(LiveOutbox.started(UUID.fromString(envelope.eventId()),
        live.getLiveUuid(), live.getShopId(), EventJson.toJson(envelope),
        envelope.occurredAt().atZone(LIVE_ZONE).toLocalDateTime()));
  }

  private void publishEnded(Live live) {
    EventEnvelope<LiveEndedEvent> envelope = EventEnvelope.of(new LiveEndedEvent(
        live.getLiveUuid(), live.getShopId(), live.getStartedAt(), live.getEndedAt(),
        live.getEndReason().name()));
    liveOutboxRepository.save(LiveOutbox.ended(UUID.fromString(envelope.eventId()),
        live.getLiveUuid(), live.getShopId(), EventJson.toJson(envelope),
        envelope.occurredAt().atZone(LIVE_ZONE).toLocalDateTime()));
  }

  // 다른 쇼핑몰의 방송은 존재 여부를 드러내지 않도록 없는 방송과 같이 404로 응답한다.
  @Override
  public Live cancelBySeller(UUID shopId, UUID liveUuid, UUID userId) {
    Live live = liveRepository.findByLiveUuid(liveUuid)
        .filter(found -> found.getShopId().equals(shopId))
        .orElseThrow(() -> new BusinessException(LiveErrorCode.LIVE_NOT_FOUND));
    LocalDateTime now = LocalDateTime.now(LIVE_ZONE);
    live.cancel(now, LiveCancelReason.SELLER_CANCELED, userId);
    try {
      liveRepository.save(live);
    } catch (OptimisticLockingFailureException e) {
      throw new BusinessException(LiveErrorCode.INVALID_LIVE_STATUS_TRANSITION);
    }
    liveOutboxRepository.save(LiveOutbox.canceled(live.getLiveUuid(), live.getShopId(),
        live.getTitle(), live.getScheduledStartAt(), live.getCancelReason().name(), now));
    return live;
  }

  // 예정 종료 시각이 지난 방송은 시스템이 종료한다. 종료 사유를 TIME_LIMIT으로 남긴다.
  @Override
  public void endByScheduledTime(UUID liveUuid) {
    publishEnded(changeStatus(liveUuid,
        live -> live.end(LocalDateTime.now(LIVE_ZONE), LiveEndReason.TIME_LIMIT, null)));
  }

  // 시작 허용 시간(시작 예정 + 10분)이 지나도 시작하지 못한 대기 방송은 시스템이 취소한다.
  @Override
  public void cancelNotStarted(UUID liveUuid) {
    LocalDateTime now = LocalDateTime.now(LIVE_ZONE);
    Live live = changeStatus(liveUuid,
        found -> found.cancel(now, LiveCancelReason.NOT_STARTED_IN_TIME, null));
    liveOutboxRepository.save(LiveOutbox.canceled(live.getLiveUuid(), live.getShopId(),
        live.getTitle(), live.getScheduledStartAt(), live.getCancelReason().name(), now));
  }

  // 채팅 설정은 상태 전이가 아니므로 상태 조건 없이 버전(@Version)으로만 동시 수정을 막는다.
  @Override
  public Live changeChatEnabled(UUID shopId, UUID liveUuid, boolean chatEnabled) {
    Live live = liveRepository.findByLiveUuid(liveUuid)
        .filter(found -> found.getShopId().equals(shopId))
        .orElseThrow(() -> new BusinessException(LiveErrorCode.LIVE_NOT_FOUND));
    live.changeChatEnabled(chatEnabled, LocalDateTime.now(LIVE_ZONE));
    try {
      liveRepository.save(live);
    } catch (OptimisticLockingFailureException e) {
      throw new BusinessException(LiveErrorCode.LIVE_VERSION_CONFLICT);
    }
    return live;
  }

  // 같은 방송의 전이가 동시에 들어오면 버전(@Version) 충돌로 한쪽만 저장되고, 나머지는 잘못된 전이로 본다.
  private Live changeStatus(UUID liveUuid, Consumer<Live> transition) {
    Live live = liveRepository.findByLiveUuid(liveUuid)
        .orElseThrow(() -> new BusinessException(LiveErrorCode.LIVE_NOT_FOUND));
    transition.accept(live);
    try {
      liveRepository.save(live);
    } catch (OptimisticLockingFailureException e) {
      throw new BusinessException(LiveErrorCode.INVALID_LIVE_STATUS_TRANSITION);
    }
    return live;
  }

  private Live newLive(LiveCreateCommand command, Long thumbnailMediaId,
      List<Long> hostProfileMediaIds, LocalDateTime now) {
    Live live = Live.create(command.shopId(), command.userId(), command.category(),
        thumbnailMediaId, command.title(), command.description(),
        command.scheduledStartAt(), command.scheduledEndAt(), now);
    command.hashtags().forEach(live::addHashtag);
    for (int i = 0; i < command.hosts().size(); i++) {
      Host host = command.hosts().get(i);
      Long imageMediaId = hostProfileMediaIds == null ? null : hostProfileMediaIds.get(i);
      live.addHost(host.nickname(), imageMediaId, i);
    }
    return live;
  }

  private static List<Live.HostInput> toHostInputs(List<LiveUpdateCommand.Host> hosts,
      List<Long> hostProfileMediaIds) {
    if (hosts == null) {
      return null;
    }
    return IntStream.range(0, hosts.size())
        .mapToObj(i -> new Live.HostInput(hosts.get(i).nickname(), hostProfileMediaIds.get(i)))
        .toList();
  }

  private void validateNoOverlap(Live live) {
    if (liveRepository.existsOverlappingSchedule(live.getShopId(), ACTIVE_STATUSES,
        live.getScheduledStartAt(), live.getScheduledEndAt())) {
      throw new BusinessException(LiveErrorCode.LIVE_SCHEDULE_OVERLAPPED);
    }
  }

  private void validateScheduledLimit(Live live) {
    long scheduled = liveRepository.countByShopIdAndStatusIn(live.getShopId(), WAITING_STATUSES);
    if (scheduled >= MAX_SCHEDULED_LIVES) {
      throw new BusinessException(LiveErrorCode.SCHEDULED_LIVE_LIMIT_EXCEEDED);
    }
  }

  private void validateDailyLimit(Live live) {
    LocalDateTime dayStart = live.getScheduledStartAt().toLocalDate().atStartOfDay();
    long daily = liveRepository.countByScheduledStartBetween(live.getShopId(),
        LiveStatus.CANCELED, dayStart, dayStart.plusDays(1));
    if (daily >= MAX_DAILY_LIVES) {
      throw new BusinessException(LiveErrorCode.DAILY_LIVE_LIMIT_EXCEEDED);
    }
  }
}
