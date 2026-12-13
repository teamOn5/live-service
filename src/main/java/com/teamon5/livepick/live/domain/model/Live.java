package com.teamon5.livepick.live.domain.model;

import com.msa.common.core.error.BusinessException;
import com.teamon5.livepick.live.domain.enums.LiveCancelReason;
import com.teamon5.livepick.live.domain.enums.LiveCategory;
import com.teamon5.livepick.live.domain.enums.LiveEndReason;
import com.teamon5.livepick.live.domain.enums.LiveStatus;
import com.teamon5.livepick.live.domain.exception.LiveErrorCode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;

@Getter
public class Live {

  public record HostInput(String name, Long imageMediaId) {
  }

  private static final int MAX_TITLE_LENGTH = 20;
  private static final int MAX_DESCRIPTION_LENGTH = 100;
  private static final int MAX_HASHTAGS = 5;
  private static final int MAX_HOSTS = 5;
  private static final int AUTO_CANCEL_MINUTES = 10;
  private static final List<LiveStatus> CHAT_SETTABLE_STATUSES =
      List.of(LiveStatus.CREATED, LiveStatus.RUNNING, LiveStatus.PAUSED);

  private Long id;
  private final UUID liveUuid;
  private final UUID shopId;
  private final UUID createdBy;
  private String title;
  private String description;
  private Long thumbnailMediaId;
  private LiveCategory category;

  @Getter(AccessLevel.NONE)
  private final LiveSchedule schedule;
  private LiveStatus status;
  private LiveEndReason endReason;
  private LiveCancelReason cancelReason;
  private boolean chatEnabled;
  private LocalDateTime startedAt;
  private LocalDateTime endedAt;
  private LocalDateTime canceledAt;
  private UUID endedBy;
  private UUID canceledBy;
  private final LocalDateTime createdAt;
  private LocalDateTime updatedAt;
  private LocalDateTime deletedAt;
  private Long version;
  private final List<LiveHashtag> hashtags = new ArrayList<>();
  private final List<LiveHost> hosts = new ArrayList<>();
  private final List<LiveNotice> notices = new ArrayList<>();

  private Live(UUID liveUuid, UUID shopId, UUID createdBy, LiveCategory category,
      Long thumbnailMediaId, String title, String description, LiveSchedule schedule,
      LocalDateTime now) {
    validateTitle(title);
    validateDescription(description);
    if (!schedule.scheduledStartAt().isAfter(Objects.requireNonNull(now))) {
      throw new BusinessException(LiveErrorCode.INVALID_LIVE_SCHEDULE);
    }
    this.liveUuid = liveUuid;
    this.shopId = Objects.requireNonNull(shopId);
    this.createdBy = Objects.requireNonNull(createdBy);
    this.category = Objects.requireNonNull(category);
    this.thumbnailMediaId = thumbnailMediaId;
    this.title = title;
    this.description = description;
    this.schedule = Objects.requireNonNull(schedule);
    this.status = LiveStatus.CREATED;
    this.chatEnabled = true;
    this.createdAt = Objects.requireNonNull(now);
    this.updatedAt = now;
  }

  private Live(Long id, UUID liveUuid, UUID shopId, UUID createdBy, String title,
      String description, Long thumbnailMediaId, LiveCategory category, LiveSchedule schedule,
      LiveStatus status, LiveEndReason endReason, LiveCancelReason cancelReason,
      boolean chatEnabled, LocalDateTime startedAt, LocalDateTime endedAt,
      LocalDateTime canceledAt, UUID endedBy, UUID canceledBy, LocalDateTime createdAt,
      LocalDateTime updatedAt, LocalDateTime deletedAt, Long version) {
    this.id = id;
    this.liveUuid = liveUuid;
    this.shopId = shopId;
    this.createdBy = createdBy;
    this.title = title;
    this.description = description;
    this.thumbnailMediaId = thumbnailMediaId;
    this.category = category;
    this.schedule = schedule;
    this.status = status;
    this.endReason = endReason;
    this.cancelReason = cancelReason;
    this.chatEnabled = chatEnabled;
    this.startedAt = startedAt;
    this.endedAt = endedAt;
    this.canceledAt = canceledAt;
    this.endedBy = endedBy;
    this.canceledBy = canceledBy;
    this.createdAt = createdAt;
    this.updatedAt = updatedAt;
    this.deletedAt = deletedAt;
    this.version = version;
  }

  public static Live restore(Long id, UUID liveUuid, UUID shopId, UUID createdBy, String title,
      String description, Long thumbnailMediaId, LiveCategory category,
      LocalDateTime scheduledStartAt, LocalDateTime scheduledEndAt, LiveStatus status,
      LiveEndReason endReason, LiveCancelReason cancelReason, boolean chatEnabled,
      LocalDateTime startedAt, LocalDateTime endedAt, LocalDateTime canceledAt, UUID endedBy,
      UUID canceledBy, LocalDateTime createdAt, LocalDateTime updatedAt,
      LocalDateTime deletedAt, Long version, List<LiveHashtag> hashtags, List<LiveHost> hosts,
      List<LiveNotice> notices) {
    Live live = new Live(id, liveUuid, shopId, createdBy, title, description, thumbnailMediaId,
        category, new LiveSchedule(scheduledStartAt, scheduledEndAt), status, endReason,
        cancelReason, chatEnabled, startedAt, endedAt, canceledAt, endedBy, canceledBy,
        createdAt, updatedAt, deletedAt, version);
    live.hashtags.addAll(hashtags);
    live.hosts.addAll(hosts);
    live.notices.addAll(notices);
    return live;
  }

  public static Live create(UUID shopId, UUID createdBy, LiveCategory category,
      Long thumbnailMediaId, String title, String description, LocalDateTime scheduledStartAt,
      LocalDateTime scheduledEndAt, LocalDateTime now) {
    return new Live(UUID.randomUUID(), shopId, createdBy, category, thumbnailMediaId,
        title, description, new LiveSchedule(scheduledStartAt, scheduledEndAt), now);
  }

  public LocalDateTime getScheduledStartAt() {
    return schedule.scheduledStartAt();
  }

  public LocalDateTime getScheduledEndAt() {
    return schedule.scheduledEndAt();
  }

  public LocalDateTime getAutoCancelAt() {
    return schedule.scheduledStartAt().plusMinutes(AUTO_CANCEL_MINUTES);
  }

  public void checkEditable(Long expectedVersion) {
    if (status != LiveStatus.CREATED) {
      throw new BusinessException(LiveErrorCode.INVALID_LIVE_STATUS_TRANSITION);
    }
    if (!Objects.equals(version, expectedVersion)) {
      throw new BusinessException(LiveErrorCode.LIVE_VERSION_CONFLICT);
    }
  }

  // null인 값은 바꾸지 않는다. 해시태그와 호스트는 보내면 전체를 교체한다.
  public void update(String title, String description, LiveCategory category,
      Long thumbnailMediaId, List<String> hashtags, List<HostInput> hosts, LocalDateTime now) {
    if (title != null) {
      validateTitle(title);
      this.title = title;
    }
    if (description != null) {
      validateDescription(description);
      this.description = description;
    }
    if (category != null) {
      this.category = category;
    }
    if (thumbnailMediaId != null) {
      this.thumbnailMediaId = thumbnailMediaId;
    }
    if (hashtags != null) {
      this.hashtags.clear();
      hashtags.forEach(this::addHashtag);
    }
    if (hosts != null) {
      this.hosts.clear();
      for (int i = 0; i < hosts.size(); i++) {
        HostInput host = hosts.get(i);
        addHost(host.name(), host.imageMediaId(), i);
      }
    }
    this.updatedAt = Objects.requireNonNull(now);
  }

  public void ready(LocalDateTime now) {
    changeStatus(LiveStatus.READY, now, LiveStatus.CREATED);
  }

  public void start(LocalDateTime now) {
    changeStatus(LiveStatus.RUNNING, now, LiveStatus.CREATED, LiveStatus.READY);
    this.startedAt = now;
  }

  public void pause(LocalDateTime now) {
    changeStatus(LiveStatus.PAUSED, now, LiveStatus.RUNNING);
  }

  public void resume(LocalDateTime now) {
    changeStatus(LiveStatus.RUNNING, now, LiveStatus.PAUSED);
  }

  public void end(LocalDateTime now, LiveEndReason reason, UUID endedBy) {
    changeStatus(LiveStatus.TERMINATED, now, LiveStatus.RUNNING, LiveStatus.PAUSED);
    this.endedAt = now;
    this.endReason = reason;
    this.endedBy = endedBy;
  }

  public void cancel(LocalDateTime now, LiveCancelReason reason, UUID canceledBy) {
    changeStatus(LiveStatus.CANCELED, now, LiveStatus.CREATED, LiveStatus.READY);
    this.canceledAt = now;
    this.cancelReason = reason;
    this.canceledBy = canceledBy;
  }

  public void changeChatEnabled(boolean chatEnabled, LocalDateTime now) {
    if (!CHAT_SETTABLE_STATUSES.contains(status)) {
      throw new BusinessException(LiveErrorCode.CHAT_SETTING_NOT_ALLOWED);
    }
    this.chatEnabled = chatEnabled;
    this.updatedAt = Objects.requireNonNull(now);
  }

  public void addHashtag(String tag) {
    LiveHashtag hashtag = new LiveHashtag(tag);
    if (hashtags.size() >= MAX_HASHTAGS) {
      throw new BusinessException(LiveErrorCode.ITEM_LIMIT_EXCEEDED);
    }
    if (hashtags.stream().anyMatch(h -> h.getTag().equals(tag))) {
      throw new BusinessException(LiveErrorCode.DUPLICATE_LIVE_ITEM);
    }
    hashtags.add(hashtag);
  }

  public void addHost(String name, Long imageMediaId, int displayOrder) {
    if (hosts.size() >= MAX_HOSTS) {
      throw new BusinessException(LiveErrorCode.ITEM_LIMIT_EXCEEDED);
    }
    hosts.add(new LiveHost(name, imageMediaId, displayOrder));
  }

  public void addNotice(String content, UUID author, LocalDateTime now) {
    notices.add(new LiveNotice(content, author, now));
  }

  public List<LiveHashtag> getHashtags() {
    return Collections.unmodifiableList(hashtags);
  }

  public List<LiveHost> getHosts() {
    return Collections.unmodifiableList(hosts);
  }

  public List<LiveNotice> getNotices() {
    return Collections.unmodifiableList(notices);
  }

  private static void validateTitle(String title) {
    if (title == null || title.isBlank() || title.length() > MAX_TITLE_LENGTH) {
      throw new BusinessException(LiveErrorCode.INVALID_LIVE_TITLE);
    }
  }

  private static void validateDescription(String description) {
    if (description != null && description.length() > MAX_DESCRIPTION_LENGTH) {
      throw new BusinessException(LiveErrorCode.INVALID_LIVE_DESCRIPTION);
    }
  }

  private void changeStatus(LiveStatus to, LocalDateTime now, LiveStatus... allowedFrom) {
    Objects.requireNonNull(now);
    if (!Arrays.asList(allowedFrom).contains(this.status)) {
      throw new BusinessException(LiveErrorCode.INVALID_LIVE_STATUS_TRANSITION);
    }
    this.status = to;
    this.updatedAt = now;
  }
}
