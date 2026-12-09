package com.teamon5.livepick.livereservation.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.teamon5.livepick.livereservation.domain.repository.LiveReservationRepository;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class LiveReservationQueryServiceImplTest {

  private final LiveReservationRepository repository = mock(LiveReservationRepository.class);
  private final LiveReservationQueryService service =
      new LiveReservationQueryServiceImpl(repository);

  @Test
  void 사용자가_예약한_라이브_UUID를_반환한다() {
    UUID userId = UUID.randomUUID();
    UUID first = UUID.randomUUID();
    UUID second = UUID.randomUUID();
    when(repository.findLiveUuidsByUserId(userId)).thenReturn(List.of(first, second));

    assertThat(service.findReservedLiveUuids(userId)).containsExactlyInAnyOrder(first, second);
  }

  @Test
  void 예약이_없으면_빈_집합을_반환한다() {
    UUID userId = UUID.randomUUID();
    when(repository.findLiveUuidsByUserId(userId)).thenReturn(List.of());

    assertThat(service.findReservedLiveUuids(userId)).isEmpty();
  }

  @Test
  void 사용자가_라이브를_예약했는지_반환한다() {
    UUID liveUuid = UUID.randomUUID();
    UUID userId = UUID.randomUUID();
    when(repository.existsByLiveUuidAndUserId(liveUuid, userId)).thenReturn(true);

    assertThat(service.isReserved(liveUuid, userId)).isTrue();
    assertThat(service.isReserved(UUID.randomUUID(), userId)).isFalse();
  }

  @Test
  void 라이브의_예약자_사용자_ID_목록을_반환한다() {
    UUID liveUuid = UUID.randomUUID();
    UUID first = UUID.randomUUID();
    UUID second = UUID.randomUUID();
    when(repository.findUserIdsByLiveUuid(liveUuid)).thenReturn(List.of(first, second));

    assertThat(service.findReservedUserIds(liveUuid)).containsExactly(first, second);
  }
}
