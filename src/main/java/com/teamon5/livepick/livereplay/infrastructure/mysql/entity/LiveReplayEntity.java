package com.teamon5.livepick.livereplay.infrastructure.mysql.entity;

import com.teamon5.livepick.livereplay.domain.enums.ReplayStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "live_replays")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class LiveReplayEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "live_uuid", nullable = false, unique = true, length = 36, updatable = false)
  private UUID liveUuid;

  @Column(name = "video_media_id")
  private Long videoMediaId;

  @Enumerated(EnumType.STRING)
  @Column(name = "status", nullable = false, length = 20)
  private ReplayStatus status;

  @Column(name = "retry_count", nullable = false)
  private int retryCount;

  @Column(name = "duration_sec")
  private Integer durationSec;

  @Column(name = "created_at", nullable = false, updatable = false)
  private LocalDateTime createdAt;

  @Column(name = "ready_at")
  private LocalDateTime readyAt;

  public LiveReplayEntity(Long id, UUID liveUuid, Long videoMediaId, ReplayStatus status,
      int retryCount, Integer durationSec, LocalDateTime createdAt, LocalDateTime readyAt) {
    this.id = id;
    this.liveUuid = liveUuid;
    this.videoMediaId = videoMediaId;
    this.status = status;
    this.retryCount = retryCount;
    this.durationSec = durationSec;
    this.createdAt = createdAt;
    this.readyAt = readyAt;
  }
}
