package com.teamon5.livepick.liveproduct.domain.repository;

import com.teamon5.livepick.liveproduct.domain.model.LiveProduct;
import java.util.List;

public interface LiveProductRepository {

  void saveAll(List<LiveProduct> products);
}
