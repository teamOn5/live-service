package com.teamon5.livepick.liveproduct.domain.model;

import com.msa.common.core.error.BusinessException;
import com.msa.common.core.error.CommonErrorCode;
import java.time.LocalDateTime;
import java.util.Objects;
import java.util.UUID;
import lombok.Getter;

@Getter
public class LiveProduct {

  private Long id;
  private final UUID liveUuid;
  private final UUID productId;
  private final UUID productOptionId;
  private final int displayOrder;
  private final LocalDateTime createdAt;

  public LiveProduct(UUID liveUuid, UUID productId, UUID productOptionId, int displayOrder,
      LocalDateTime createdAt) {
    if (displayOrder < 0) {
      throw new BusinessException(CommonErrorCode.INVALID_INPUT);
    }
    this.liveUuid = Objects.requireNonNull(liveUuid);
    this.productId = Objects.requireNonNull(productId);
    this.productOptionId = Objects.requireNonNull(productOptionId);
    this.displayOrder = displayOrder;
    this.createdAt = Objects.requireNonNull(createdAt);
  }

  public static LiveProduct restore(Long id, UUID liveUuid, UUID productId,
      UUID productOptionId, int displayOrder, LocalDateTime createdAt) {
    LiveProduct product = new LiveProduct(liveUuid, productId, productOptionId, displayOrder,
        createdAt);
    product.id = id;
    return product;
  }
}
