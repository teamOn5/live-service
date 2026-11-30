package com.teamon5.livepick.live.infrastructure.mysql.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "live_hashtags",
    uniqueConstraints = @UniqueConstraint(columnNames = {"live_uuid", "tag"}))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class LiveHashtagEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "live_uuid", nullable = false, length = 36, updatable = false)
  private UUID liveUuid;

  @Column(name = "tag", nullable = false, length = 10)
  private String tag;

  public LiveHashtagEntity(Long id, UUID liveUuid, String tag) {
    this.id = id;
    this.liveUuid = liveUuid;
    this.tag = tag;
  }
}
