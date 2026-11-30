package com.teamon5.livepick.live.infrastructure;

import com.teamon5.livepick.live.domain.model.Live;
import com.teamon5.livepick.live.domain.model.LiveHashtag;
import com.teamon5.livepick.live.domain.model.LiveHost;
import com.teamon5.livepick.live.domain.model.LiveNotice;
import java.util.List;

final class LiveEntityMapper {

  private LiveEntityMapper() {
  }

  static LiveEntity toEntity(Live live) {
    return new LiveEntity(live.getId(), live.getLiveUuid(), live.getShopId(),
        live.getCreatedBy(), live.getTitle(), live.getDescription(), live.getThumbnailMediaId(),
        live.getCategoryId(), live.getScheduledStartAt(), live.getScheduledEndAt(),
        live.getStatus(), live.getEndReason(), live.getCancelReason(), live.isChatEnabled(),
        live.getStartedAt(), live.getEndedAt(), live.getCanceledAt(), live.getEndedBy(),
        live.getCanceledBy(), live.getCreatedAt(), live.getUpdatedAt(), live.getDeletedAt(),
        live.getVersion());
  }

  static List<LiveHashtagEntity> toHashtagEntities(Live live) {
    return live.getHashtags().stream()
        .map(h -> new LiveHashtagEntity(h.getId(), live.getLiveUuid(), h.getTag()))
        .toList();
  }

  static List<LiveHostEntity> toHostEntities(Live live) {
    return live.getHosts().stream()
        .map(h -> new LiveHostEntity(h.getId(), live.getLiveUuid(), h.getName(),
            h.getImageMediaId(), h.getDisplayOrder()))
        .toList();
  }

  static List<LiveNoticeEntity> toNoticeEntities(Live live) {
    return live.getNotices().stream()
        .map(n -> new LiveNoticeEntity(n.getId(), live.getLiveUuid(), n.getContent(),
            n.getCreatedBy(), n.getCreatedAt()))
        .toList();
  }

  static Live toDomain(LiveEntity entity, List<LiveHashtagEntity> hashtags,
      List<LiveHostEntity> hosts, List<LiveNoticeEntity> notices) {
    return Live.restore(entity.getId(), entity.getLiveUuid(), entity.getShopId(),
        entity.getCreatedBy(), entity.getTitle(), entity.getDescription(),
        entity.getThumbnailMediaId(), entity.getCategoryId(), entity.getScheduledStartAt(),
        entity.getScheduledEndAt(), entity.getStatus(), entity.getEndReason(),
        entity.getCancelReason(), entity.isChatEnabled(), entity.getStartedAt(),
        entity.getEndedAt(), entity.getCanceledAt(), entity.getEndedBy(),
        entity.getCanceledBy(), entity.getCreatedAt(), entity.getUpdatedAt(),
        entity.getDeletedAt(), entity.getVersion(),
        hashtags.stream().map(h -> LiveHashtag.restore(h.getId(), h.getTag())).toList(),
        hosts.stream()
            .map(h -> LiveHost.restore(h.getId(), h.getName(), h.getImageMediaId(),
                h.getDisplayOrder()))
            .toList(),
        notices.stream()
            .map(n -> LiveNotice.restore(n.getId(), n.getContent(), n.getCreatedBy(),
                n.getCreatedAt()))
            .toList());
  }
}
