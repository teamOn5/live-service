package com.teamon5.livepick.liveproduct.infrastructure.mysql.mapper;

import com.teamon5.livepick.liveproduct.domain.model.LiveProduct;
import com.teamon5.livepick.liveproduct.infrastructure.mysql.entity.LiveProductEntity;

public final class LiveProductEntityMapper {

  private LiveProductEntityMapper() {
  }

  public static LiveProductEntity toEntity(LiveProduct product) {
    return new LiveProductEntity(product.getId(), product.getLiveUuid(), product.getProductId(),
        product.getProductOptionId(), product.getOptionName(), product.getDisplayOrder(),
        product.getCreatedAt());
  }

  public static LiveProduct toDomain(LiveProductEntity entity) {
    return LiveProduct.restore(entity.getId(), entity.getLiveUuid(), entity.getProductId(),
        entity.getProductOptionId(), entity.getOptionName(), entity.getDisplayOrder(),
        entity.getCreatedAt());
  }
}
