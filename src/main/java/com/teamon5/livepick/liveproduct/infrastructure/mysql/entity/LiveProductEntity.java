package com.teamon5.livepick.liveproduct.infrastructure.mysql.entity;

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
@Table(name = "live_products",
    uniqueConstraints = @UniqueConstraint(columnNames = {"live_uuid", "product_option_id"}))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class LiveProductEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "live_uuid", nullable = false, length = 36, updatable = false)
  private UUID liveUuid;

  @Column(name = "product_id", nullable = false, length = 36)
  private UUID productId;

  @Column(name = "product_option_id", nullable = false, length = 36)
  private UUID productOptionId;

  @Column(name = "option_name", nullable = false)
  private String optionName;

  @Column(name = "display_order", nullable = false)
  private int displayOrder;

  @Column(name = "created_at", nullable = false, updatable = false)
  private LocalDateTime createdAt;

  public LiveProductEntity(Long id, UUID liveUuid, UUID productId, UUID productOptionId,
      String optionName, int displayOrder, LocalDateTime createdAt) {
    this.id = id;
    this.liveUuid = liveUuid;
    this.productId = productId;
    this.productOptionId = productOptionId;
    this.optionName = optionName;
    this.displayOrder = displayOrder;
    this.createdAt = createdAt;
  }
}
