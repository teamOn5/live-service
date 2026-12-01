package com.teamon5.livepick.liveproduct.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import com.msa.common.core.error.BusinessException;
import com.teamon5.livepick.liveproduct.application.dto.LiveProductCommand;
import com.teamon5.livepick.liveproduct.domain.exception.LiveProductErrorCode;
import com.teamon5.livepick.liveproduct.domain.model.LiveProduct;
import com.teamon5.livepick.liveproduct.domain.repository.LiveProductRepository;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class LiveProductServiceImplTest {

  private static final UUID LIVE_UUID = UUID.randomUUID();
  private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 1, 9, 0);

  private final LiveProductRepository repository = mock(LiveProductRepository.class);
  private final LiveProductService service = new LiveProductServiceImpl(repository);

  @Test
  @SuppressWarnings("unchecked")
  void 요청_순서대로_노출_순서를_매겨_저장한다() {
    UUID product = UUID.randomUUID();
    UUID first = UUID.randomUUID();
    UUID second = UUID.randomUUID();

    service.register(LIVE_UUID, List.of(new LiveProductCommand(product, first),
        new LiveProductCommand(product, second)), NOW);

    ArgumentCaptor<List<LiveProduct>> captor = ArgumentCaptor.forClass(List.class);
    verify(repository).saveAll(captor.capture());
    assertThat(captor.getValue()).extracting(LiveProduct::getProductOptionId)
        .containsExactly(first, second);
    assertThat(captor.getValue()).extracting(LiveProduct::getDisplayOrder)
        .containsExactly(0, 1);
    assertThat(captor.getValue()).extracting(LiveProduct::getLiveUuid).containsOnly(LIVE_UUID);
  }

  @Test
  void 같은_옵션이_두_번_들어오면_400() {
    UUID option = UUID.randomUUID();

    assertThatThrownBy(() -> service.register(LIVE_UUID,
        List.of(new LiveProductCommand(UUID.randomUUID(), option),
            new LiveProductCommand(UUID.randomUUID(), option)), NOW))
        .isInstanceOf(BusinessException.class)
        .extracting("errorCode").isEqualTo(LiveProductErrorCode.DUPLICATE_LIVE_PRODUCT_OPTION);
    verifyNoInteractions(repository);
  }

  @Test
  void 상품이_없거나_5개를_넘으면_예외가_발생한다() {
    List<LiveProductCommand> six = IntStream.range(0, 6)
        .mapToObj(i -> new LiveProductCommand(UUID.randomUUID(), UUID.randomUUID()))
        .toList();

    assertThatThrownBy(() -> service.register(LIVE_UUID, List.of(), NOW))
        .isInstanceOf(BusinessException.class);
    assertThatThrownBy(() -> service.register(LIVE_UUID, six, NOW))
        .isInstanceOf(BusinessException.class);
    verifyNoInteractions(repository);
  }
}
