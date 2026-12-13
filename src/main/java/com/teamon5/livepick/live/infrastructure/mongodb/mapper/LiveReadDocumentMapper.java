package com.teamon5.livepick.live.infrastructure.mongodb.mapper;

import com.teamon5.livepick.live.domain.enums.EnrichmentStatus;
import com.teamon5.livepick.live.domain.model.LiveReadModel;
import com.teamon5.livepick.live.infrastructure.mongodb.document.LiveReadDocument;

public final class LiveReadDocumentMapper {

  private LiveReadDocumentMapper() {
  }

  public static LiveReadDocument toDocument(LiveReadModel m) {
    return new LiveReadDocument(m.liveUuid(), m.status(), m.endReason(), m.cancelReason(),
        m.title(), m.description(), m.thumbnail(), m.category(), m.hashtags(),
        m.scheduledStartAt(), m.scheduledEndAt(), m.autoCancelAt(), m.startedAt(),
        m.endedAt(), m.canceledAt(), m.shop(), m.hosts(), m.products(), m.coupons(),
        m.hasCoupon(), m.chatEnabled(), m.chatChannel(), m.playbackUrl(), m.notice(),
        m.replay(), m.stats(), m.viewerCount(), m.reservationCount(), m.deleted(), m.version(),
        m.lastEventId(), m.createdAt(), m.updatedAt(), m.enrichmentStatus(),
        m.enrichmentAttempts());
  }

  public static LiveReadModel toDomain(LiveReadDocument d) {
    return new LiveReadModel(d.liveUuid(), d.status(), d.endReason(), d.cancelReason(),
        d.title(), d.description(), d.thumbnail(), d.category(), d.hashtags(),
        d.scheduledStartAt(), d.scheduledEndAt(), d.autoCancelAt(), d.startedAt(),
        d.endedAt(), d.canceledAt(), d.shop(), d.hosts(), d.products(), d.coupons(),
        d.hasCoupon(), d.chatEnabled(), d.chatChannel(), d.playbackUrl(), d.notice(),
        d.replay(), d.stats(), viewerCountOrZero(d.viewerCount()), d.reservationCount(),
        d.deleted(), d.version(), d.lastEventId(), d.createdAt(), d.updatedAt(),
        enrichmentStatusOrCompleted(d.enrichmentStatus()), attemptsOrZero(d.enrichmentAttempts()));
  }

  // 시청자 수 집계가 아직 한 번도 반영되지 않은 문서에는 viewerCount 필드가 없다.
  private static long viewerCountOrZero(Long viewerCount) {
    return viewerCount == null ? 0L : viewerCount;
  }

  // 보강 필드가 도입되기 전에 저장된 문서에는 이 필드가 없다.
  private static EnrichmentStatus enrichmentStatusOrCompleted(EnrichmentStatus status) {
    return status == null ? EnrichmentStatus.COMPLETED : status;
  }

  private static int attemptsOrZero(Integer attempts) {
    return attempts == null ? 0 : attempts;
  }
}
