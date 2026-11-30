package com.teamon5.livepick.liveproduct.infrastructure.mysql.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import com.teamon5.livepick.liveproduct.domain.model.LiveProduct;
import com.teamon5.livepick.liveproduct.infrastructure.mysql.entity.LiveProductEntity;
import java.time.LocalDateTime;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class LiveProductEntityMapperTest {

  private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 1, 9, 0);

  @Test
  void 상품을_엔티티로_변환하면_모든_필드가_옮겨진다() {
    LiveProduct product = new LiveProduct(UUID.randomUUID(), UUID.randomUUID(),
        UUID.randomUUID(), "베이지 / M", 1, NOW);

    LiveProductEntity entity = LiveProductEntityMapper.toEntity(product);

    assertThat(entity.getId()).isNull();
    assertThat(entity.getLiveUuid()).isEqualTo(product.getLiveUuid());
    assertThat(entity.getProductId()).isEqualTo(product.getProductId());
    assertThat(entity.getProductOptionId()).isEqualTo(product.getProductOptionId());
    assertThat(entity.getOptionName()).isEqualTo("베이지 / M");
    assertThat(entity.getDisplayOrder()).isEqualTo(1);
    assertThat(entity.getCreatedAt()).isEqualTo(NOW);
  }

  @Test
  void 엔티티를_도메인으로_복원하면_id가_유지된다() {
    LiveProductEntity entity = new LiveProductEntity(7L, UUID.randomUUID(), UUID.randomUUID(),
        UUID.randomUUID(), "베이지 / M", 2, NOW);

    LiveProduct product = LiveProductEntityMapper.toDomain(entity);

    assertThat(product.getId()).isEqualTo(7L);
    assertThat(product.getLiveUuid()).isEqualTo(entity.getLiveUuid());
    assertThat(product.getProductOptionId()).isEqualTo(entity.getProductOptionId());
    assertThat(product.getDisplayOrder()).isEqualTo(2);
  }
}
