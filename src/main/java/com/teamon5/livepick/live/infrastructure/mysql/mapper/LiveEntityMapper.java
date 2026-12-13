package com.teamon5.livepick.live.infrastructure.mysql.mapper;

import com.teamon5.livepick.live.domain.model.Live;
import com.teamon5.livepick.live.domain.model.LiveHashtag;
import com.teamon5.livepick.live.domain.model.LiveHost;
import com.teamon5.livepick.live.domain.model.LiveNotice;
import com.teamon5.livepick.live.infrastructure.mysql.entity.LiveEntity;
import com.teamon5.livepick.live.infrastructure.mysql.entity.LiveHashtagEntity;
import com.teamon5.livepick.live.infrastructure.mysql.entity.LiveHostEntity;
import com.teamon5.livepick.live.infrastructure.mysql.entity.LiveNoticeEntity;
import java.util.List;

public final class LiveEntityMapper {

  private LiveEntityMapper() {
  }

  public static LiveEntity toEntity(Live live) {
    return new LiveEntity(live.getId(), live.getLiveUuid(), live.getShopId(),
        live.getCreatedBy(), live.getTitle(), live.getDescription(), live.getThumbnailMediaId(),
        live.getCategory(), live.getScheduledStartAt(), live.getScheduledEndAt(),
        live.getStatus(), live.getEndReason(), live.getCancelReason(), live.isChatEnabled(),
        live.getStartedAt(), live.getEndedAt(), live.getCanceledAt(), live.getEndedBy(),
        live.getCanceledBy(), live.getCreatedAt(), live.getUpdatedAt(), live.getDeletedAt(),
        live.getVersion());
  }

  // 해시태그와 호스트는 저장할 때 기존 행을 지우고 새 행으로 다시 넣으므로 식별자를 쓰지 않는다.
  public static List<LiveHashtagEntity> toHashtagEntities(Live live) {
    return live.getHashtags().stream()
        .map(h -> new LiveHashtagEntity(null, live.getLiveUuid(), h.getTag()))
        .toList();
  }

  public static List<LiveHostEntity> toHostEntities(Live live) {
    return live.getHosts().stream()
        .map(h -> new LiveHostEntity(null, live.getLiveUuid(), h.getName(),
            h.getImageMediaId(), h.getDisplayOrder()))
        .toList();
  }

  public static List<LiveNoticeEntity> toNoticeEntities(Live live) {
    return live.getNotices().stream()
        .map(n -> new LiveNoticeEntity(n.getId(), live.getLiveUuid(), n.getContent(),
            n.getCreatedBy(), n.getCreatedAt()))
        .toList();
  }

  public static Live toDomain(LiveEntity entity, List<LiveHashtagEntity> hashtags,
      List<LiveHostEntity> hosts, List<LiveNoticeEntity> notices) {
    return Live.restore(entity.getId(), entity.getLiveUuid(), entity.getShopId(),
        entity.getCreatedBy(), entity.getTitle(), entity.getDescription(),
        entity.getThumbnailMediaId(), entity.getCategory(), entity.getScheduledStartAt(),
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
