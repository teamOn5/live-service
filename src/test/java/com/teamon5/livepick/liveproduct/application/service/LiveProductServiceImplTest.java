package com.teamon5.livepick.liveproduct.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.msa.common.core.error.BusinessException;
import com.teamon5.livepick.live.domain.exception.LiveErrorCode;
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
  private static final UUID PRODUCT_ID = UUID.randomUUID();
  private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 1, 9, 0);

  private final LiveProductRepository repository = mock(LiveProductRepository.class);
  private final LiveProductService service = new LiveProductServiceImpl(repository);

  @Test
  @SuppressWarnings("unchecked")
  void 요청_순서대로_노출_순서를_매겨_저장한다() {
    UUID first = UUID.randomUUID();
    UUID second = UUID.randomUUID();

    service.register(LIVE_UUID, List.of(new LiveProductCommand(PRODUCT_ID, first),
        new LiveProductCommand(PRODUCT_ID, second)), NOW);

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
    List<LiveProductCommand> six = commands(6);

    assertThatThrownBy(() -> service.register(LIVE_UUID, List.of(), NOW))
        .isInstanceOf(BusinessException.class);
    assertThatThrownBy(() -> service.register(LIVE_UUID, six, NOW))
        .isInstanceOf(BusinessException.class);
    verifyNoInteractions(repository);
  }

  @Test
  void 추가하면_마지막_노출_순서_뒤에_붙여_저장하고_추가한_상품을_반환한다() {
    when(repository.findByLiveUuid(LIVE_UUID))
        .thenReturn(List.of(linked(UUID.randomUUID(), 0), linked(UUID.randomUUID(), 2)));
    List<LiveProductCommand> commands = commands(2);

    List<LiveProduct> added = service.add(LIVE_UUID, commands);

    verify(repository).saveAll(added);
    assertThat(added).extracting(LiveProduct::getProductOptionId)
        .containsExactly(commands.get(0).productOptionId(), commands.get(1).productOptionId());
    assertThat(added).extracting(LiveProduct::getDisplayOrder).containsExactly(3, 4);
  }

  @Test
  void 연결된_상품과_합쳐_5개를_넘으면_409() {
    when(repository.findByLiveUuid(LIVE_UUID)).thenReturn(IntStream.range(0, 4)
        .mapToObj(i -> linked(UUID.randomUUID(), i))
        .toList());

    assertThatThrownBy(() -> service.add(LIVE_UUID, commands(2)))
        .isInstanceOf(BusinessException.class)
        .extracting("errorCode").isEqualTo(LiveProductErrorCode.LIVE_PRODUCT_LIMIT_EXCEEDED);
    verify(repository, never()).saveAll(any());
  }

  @Test
  void 이미_연결된_옵션을_추가하면_409() {
    UUID option = UUID.randomUUID();
    when(repository.findByLiveUuid(LIVE_UUID)).thenReturn(List.of(linked(option, 0)));

    assertThatThrownBy(() -> service.add(LIVE_UUID,
        List.of(new LiveProductCommand(PRODUCT_ID, option))))
        .isInstanceOf(BusinessException.class)
        .extracting("errorCode").isEqualTo(LiveErrorCode.DUPLICATE_LIVE_ITEM);
    verify(repository, never()).saveAll(any());
  }

  @Test
  void 추가_요청_안에_같은_옵션이_있으면_조회하지_않고_400() {
    UUID option = UUID.randomUUID();

    assertThatThrownBy(() -> service.add(LIVE_UUID,
        List.of(new LiveProductCommand(PRODUCT_ID, option),
            new LiveProductCommand(PRODUCT_ID, option))))
        .isInstanceOf(BusinessException.class)
        .extracting("errorCode").isEqualTo(LiveProductErrorCode.DUPLICATE_LIVE_PRODUCT_OPTION);
    verifyNoInteractions(repository);
  }

  @Test
  void 삭제하면_해당_옵션의_연결을_지운다() {
    UUID option = UUID.randomUUID();
    LiveProduct target = linked(option, 0);
    when(repository.findByLiveUuid(LIVE_UUID))
        .thenReturn(List.of(target, linked(UUID.randomUUID(), 1)));

    service.remove(LIVE_UUID, option);

    verify(repository).delete(target);
  }

  @Test
  void 연결되지_않은_옵션을_삭제하면_404() {
    when(repository.findByLiveUuid(LIVE_UUID))
        .thenReturn(List.of(linked(UUID.randomUUID(), 0), linked(UUID.randomUUID(), 1)));

    assertThatThrownBy(() -> service.remove(LIVE_UUID, UUID.randomUUID()))
        .isInstanceOf(BusinessException.class)
        .extracting("errorCode").isEqualTo(LiveProductErrorCode.LIVE_PRODUCT_NOT_FOUND);
    verify(repository, never()).delete(any());
  }

  @Test
  void 마지막_1개는_삭제할_수_없다() {
    UUID option = UUID.randomUUID();
    when(repository.findByLiveUuid(LIVE_UUID)).thenReturn(List.of(linked(option, 0)));

    assertThatThrownBy(() -> service.remove(LIVE_UUID, option))
        .isInstanceOf(BusinessException.class)
        .extracting("errorCode").isEqualTo(LiveProductErrorCode.LAST_LIVE_PRODUCT);
    verify(repository, never()).delete(any());
  }

  private List<LiveProductCommand> commands(int count) {
    return IntStream.range(0, count)
        .mapToObj(i -> new LiveProductCommand(PRODUCT_ID, UUID.randomUUID()))
        .toList();
  }

  private LiveProduct linked(UUID productOptionId, int displayOrder) {
    return LiveProduct.restore((long) displayOrder + 1, LIVE_UUID, PRODUCT_ID, productOptionId,
        displayOrder, NOW);
  }
}
