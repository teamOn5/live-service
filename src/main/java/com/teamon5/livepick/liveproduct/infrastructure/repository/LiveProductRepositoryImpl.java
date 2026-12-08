package com.teamon5.livepick.liveproduct.infrastructure.repository;

import com.teamon5.livepick.liveproduct.domain.model.LiveProduct;
import com.teamon5.livepick.liveproduct.domain.repository.LiveProductRepository;
import com.teamon5.livepick.liveproduct.infrastructure.mysql.mapper.LiveProductEntityMapper;
import com.teamon5.livepick.liveproduct.infrastructure.mysql.repository.LiveProductJpaRepository;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class LiveProductRepositoryImpl implements LiveProductRepository {

  private final LiveProductJpaRepository liveProductJpaRepository;

  @Override
  public void saveAll(List<LiveProduct> products) {
    liveProductJpaRepository.saveAll(products.stream()
        .map(LiveProductEntityMapper::toEntity)
        .toList());
  }

  @Override
  public List<LiveProduct> findByLiveUuid(UUID liveUuid) {
    return liveProductJpaRepository.findByLiveUuid(liveUuid).stream()
        .map(LiveProductEntityMapper::toDomain)
        .toList();
  }

  @Override
  public void delete(LiveProduct product) {
    liveProductJpaRepository.deleteById(product.getId());
  }
}
