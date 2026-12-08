package com.teamon5.livepick.liveproduct.domain.repository;

import com.teamon5.livepick.liveproduct.domain.model.LiveProduct;
import java.util.List;
import java.util.UUID;

public interface LiveProductRepository {

  void saveAll(List<LiveProduct> products);

  List<LiveProduct> findByLiveUuid(UUID liveUuid);

  void delete(LiveProduct product);
}
