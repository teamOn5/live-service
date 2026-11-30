package com.teamon5.livepick.livereservation.infrastructure.mysql.entity;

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
@Table(name = "live_reservations",
    uniqueConstraints = @UniqueConstraint(columnNames = {"live_uuid", "user_id"}))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class LiveReservationEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "live_uuid", nullable = false, length = 36, updatable = false)
  private UUID liveUuid;

  @Column(name = "user_id", nullable = false, length = 36, updatable = false)
  private UUID userId;

  @Column(name = "created_at", nullable = false, updatable = false)
  private LocalDateTime createdAt;

  public LiveReservationEntity(Long id, UUID liveUuid, UUID userId, LocalDateTime createdAt) {
    this.id = id;
    this.liveUuid = liveUuid;
    this.userId = userId;
    this.createdAt = createdAt;
  }
}
