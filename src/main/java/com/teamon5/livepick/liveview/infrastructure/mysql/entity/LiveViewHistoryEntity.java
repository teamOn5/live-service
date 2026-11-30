package com.teamon5.livepick.liveview.infrastructure.mysql.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.LocalDateTime;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "live_view_histories",
    uniqueConstraints = @UniqueConstraint(columnNames = {"user_id", "live_uuid"}))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class LiveViewHistoryEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "user_id", nullable = false, length = 36, updatable = false)
  private UUID userId;

  @Column(name = "live_uuid", nullable = false, length = 36, updatable = false)
  private UUID liveUuid;

  @Column(name = "shop_id", nullable = false, length = 36, updatable = false)
  private UUID shopId;

  @Column(name = "first_viewed_at", nullable = false, updatable = false)
  private LocalDateTime firstViewedAt;

  @Column(name = "last_viewed_at", nullable = false)
  private LocalDateTime lastViewedAt;

  public LiveViewHistoryEntity(Long id, UUID userId, UUID liveUuid, UUID shopId,
      LocalDateTime firstViewedAt, LocalDateTime lastViewedAt) {
    this.id = id;
    this.userId = userId;
    this.liveUuid = liveUuid;
    this.shopId = shopId;
    this.firstViewedAt = firstViewedAt;
    this.lastViewedAt = lastViewedAt;
  }
}
