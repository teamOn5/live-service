package com.teamon5.livepick.live.infrastructure.mysql.entity;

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
@Table(name = "live_notices")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class LiveNoticeEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "live_uuid", nullable = false, length = 36, updatable = false)
  private UUID liveUuid;

  @Column(name = "content", nullable = false, length = 50)
  private String content;

  @Column(name = "created_by", nullable = false, length = 36, updatable = false)
  private UUID createdBy;

  @Column(name = "created_at", nullable = false, updatable = false)
  private LocalDateTime createdAt;

  public LiveNoticeEntity(Long id, UUID liveUuid, String content, UUID createdBy,
      LocalDateTime createdAt) {
    this.id = id;
    this.liveUuid = liveUuid;
    this.content = content;
    this.createdBy = createdBy;
    this.createdAt = createdAt;
  }
}
