package com.teamon5.livepick.live.infrastructure.mysql.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "live_hosts")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class LiveHostEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "live_uuid", nullable = false, length = 36, updatable = false)
  private UUID liveUuid;

  @Column(name = "name", nullable = false, length = 10)
  private String name;

  @Column(name = "image_media_id")
  private Long imageMediaId;

  @Column(name = "display_order", nullable = false)
  private int displayOrder;

  public LiveHostEntity(Long id, UUID liveUuid, String name, Long imageMediaId, int displayOrder) {
    this.id = id;
    this.liveUuid = liveUuid;
    this.name = name;
    this.imageMediaId = imageMediaId;
    this.displayOrder = displayOrder;
  }
}
