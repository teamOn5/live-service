package com.teamon5.livepick.liveproduct.infrastructure.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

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

  @Test
  @SuppressWarnings("unchecked")
  void 도메인_모델을_엔티티로_바꿔_저장한다() {
    LiveProduct product = new LiveProduct(UUID.randomUUID(), UUID.randomUUID(),
        UUID.randomUUID(), 0, LocalDateTime.of(2026, 12, 1, 9, 0));

    repository.saveAll(List.of(product));

    ArgumentCaptor<List<LiveProductEntity>> captor = ArgumentCaptor.forClass(List.class);
    verify(liveProductJpaRepository).saveAll(captor.capture());
    assertThat(captor.getValue()).extracting(LiveProductEntity::getProductOptionId)
        .containsExactly(product.getProductOptionId());
  }
}
