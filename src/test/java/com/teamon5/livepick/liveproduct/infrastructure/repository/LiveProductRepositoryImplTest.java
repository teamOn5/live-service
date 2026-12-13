package com.teamon5.livepick.liveproduct.infrastructure.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.teamon5.livepick.liveproduct.domain.model.LiveProduct;
import com.teamon5.livepick.liveproduct.domain.repository.LiveProductRepository;
import com.teamon5.livepick.liveproduct.infrastructure.mysql.entity.LiveProductEntity;
import com.teamon5.livepick.liveproduct.infrastructure.mysql.repository.LiveProductJpaRepository;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class LiveProductRepositoryImplTest {

  private final LiveProductJpaRepository liveProductJpaRepository =
      mock(LiveProductJpaRepository.class);
  private final LiveProductRepository repository =
      new LiveProductRepositoryImpl(liveProductJpaRepository);

  private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 1, 9, 0);

  @Test
  @SuppressWarnings("unchecked")
  void 도메인_모델을_엔티티로_바꿔_저장한다() {
    LiveProduct product = new LiveProduct(UUID.randomUUID(), UUID.randomUUID(),
        UUID.randomUUID(), 0, NOW);

    repository.saveAll(List.of(product));

    ArgumentCaptor<List<LiveProductEntity>> captor = ArgumentCaptor.forClass(List.class);
    verify(liveProductJpaRepository).saveAll(captor.capture());
    assertThat(captor.getValue()).extracting(LiveProductEntity::getProductOptionId)
        .containsExactly(product.getProductOptionId());
  }

  @Test
  void 라이브에_연결된_상품을_도메인_모델로_바꿔_조회한다() {
    UUID liveUuid = UUID.randomUUID();
    UUID option = UUID.randomUUID();
    when(liveProductJpaRepository.findByLiveUuid(liveUuid)).thenReturn(List.of(
        new LiveProductEntity(1L, liveUuid, UUID.randomUUID(), option, 0, NOW)));

    List<LiveProduct> products = repository.findByLiveUuid(liveUuid);

    assertThat(products).extracting(LiveProduct::getId).containsExactly(1L);
    assertThat(products).extracting(LiveProduct::getProductOptionId).containsExactly(option);
  }

  @Test
  void 내부_ID로_연결을_삭제한다() {
    LiveProduct product = LiveProduct.restore(7L, UUID.randomUUID(), UUID.randomUUID(),
        UUID.randomUUID(), 0, NOW);

    repository.delete(product);

    verify(liveProductJpaRepository).deleteById(7L);
  }
}
