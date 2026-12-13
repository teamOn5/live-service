package com.teamon5.livepick.livereplay.infrastructure.mysql.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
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
@Table(name = "live_replay_segments")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class RecordingSegmentEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "live_uuid", nullable = false, length = 36, updatable = false)
  private UUID liveUuid;

  @Column(name = "file_path", nullable = false, unique = true, length = 512, updatable = false)
  private String filePath;

  @Column(name = "recorded_at", nullable = false, updatable = false)
  private LocalDateTime recordedAt;

  public RecordingSegmentEntity(UUID liveUuid, String filePath, LocalDateTime recordedAt) {
    this.liveUuid = liveUuid;
    this.filePath = filePath;
    this.recordedAt = recordedAt;
  }
}
