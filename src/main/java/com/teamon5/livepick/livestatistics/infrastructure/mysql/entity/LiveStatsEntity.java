package com.teamon5.livepick.livestatistics.infrastructure.mysql.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "live_stats")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class LiveStatsEntity {

  @Id
  @Column(name = "live_uuid", length = 36, updatable = false)
  private UUID liveUuid;

  @Column(name = "peak_viewer_count", nullable = false)
  private int peakViewerCount;

  @Column(name = "unique_viewer_count", nullable = false)
  private int uniqueViewerCount;

  @Column(name = "chat_count", nullable = false)
  private int chatCount;

  @Column(name = "finalized_at", nullable = false)
  private LocalDateTime finalizedAt;

  public LiveStatsEntity(UUID liveUuid, int peakViewerCount, int uniqueViewerCount, int chatCount,
      LocalDateTime finalizedAt) {
    this.liveUuid = liveUuid;
    this.peakViewerCount = peakViewerCount;
    this.uniqueViewerCount = uniqueViewerCount;
    this.chatCount = chatCount;
    this.finalizedAt = finalizedAt;
  }
}
