package com.teamon5.livepick.live.infrastructure.mysql.entity;

import com.teamon5.livepick.live.domain.enums.LiveCancelReason;
import com.teamon5.livepick.live.domain.enums.LiveCategory;
import com.teamon5.livepick.live.domain.enums.LiveEndReason;
import com.teamon5.livepick.live.domain.enums.LiveStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.LocalDateTime;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "lives")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class LiveEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "live_uuid", nullable = false, unique = true, length = 36, updatable = false)
  private UUID liveUuid;

  @Column(name = "shop_id", nullable = false, length = 36, updatable = false)
  private UUID shopId;

  @Column(name = "created_by", nullable = false, length = 36, updatable = false)
  private UUID createdBy;

  @Column(name = "title", nullable = false, length = 20)
  private String title;

  @Column(name = "description", length = 100)
  private String description;

  @Column(name = "thumbnail_media_id")
  private Long thumbnailMediaId;

  @Enumerated(EnumType.STRING)
  @Column(name = "category", nullable = false, length = 30)
  private LiveCategory category;

  @Column(name = "scheduled_start_at", nullable = false)
  private LocalDateTime scheduledStartAt;

  @Column(name = "scheduled_end_at", nullable = false)
  private LocalDateTime scheduledEndAt;

  @Enumerated(EnumType.STRING)
  @Column(name = "status", nullable = false, length = 20)
  private LiveStatus status;

  @Enumerated(EnumType.STRING)
  @Column(name = "end_reason", length = 20)
  private LiveEndReason endReason;

  @Enumerated(EnumType.STRING)
  @Column(name = "cancel_reason", length = 30)
  private LiveCancelReason cancelReason;

  @Column(name = "chat_enabled", nullable = false)
  private boolean chatEnabled;

  @Column(name = "started_at")
  private LocalDateTime startedAt;

  @Column(name = "ended_at")
  private LocalDateTime endedAt;

  @Column(name = "canceled_at")
  private LocalDateTime canceledAt;

  @Column(name = "ended_by", length = 36)
  private UUID endedBy;

  @Column(name = "canceled_by", length = 36)
  private UUID canceledBy;

  @Column(name = "created_at", nullable = false, updatable = false)
  private LocalDateTime createdAt;

  @Column(name = "updated_at", nullable = false)
  private LocalDateTime updatedAt;

  @Column(name = "deleted_at")
  private LocalDateTime deletedAt;

  @Version
  @Column(name = "version", nullable = false)
  private Long version;

  public LiveEntity(Long id, UUID liveUuid, UUID shopId, UUID createdBy, String title,
      String description, Long thumbnailMediaId, LiveCategory category,
      LocalDateTime scheduledStartAt, LocalDateTime scheduledEndAt, LiveStatus status,
      LiveEndReason endReason, LiveCancelReason cancelReason, boolean chatEnabled,
      LocalDateTime startedAt, LocalDateTime endedAt, LocalDateTime canceledAt, UUID endedBy,
      UUID canceledBy, LocalDateTime createdAt, LocalDateTime updatedAt,
      LocalDateTime deletedAt, Long version) {
    this.id = id;
    this.liveUuid = liveUuid;
    this.shopId = shopId;
    this.createdBy = createdBy;
    this.title = title;
    this.description = description;
    this.thumbnailMediaId = thumbnailMediaId;
    this.category = category;
    this.scheduledStartAt = scheduledStartAt;
    this.scheduledEndAt = scheduledEndAt;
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
}
