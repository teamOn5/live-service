package com.teamon5.livepick.liveproduct.application.service;

import com.msa.common.core.error.BusinessException;
import com.msa.common.core.error.CommonErrorCode;
import com.teamon5.livepick.liveproduct.application.dto.LiveProductCommand;
import com.teamon5.livepick.liveproduct.domain.exception.LiveProductErrorCode;
import com.teamon5.livepick.liveproduct.domain.model.LiveProduct;
import com.teamon5.livepick.liveproduct.domain.repository.LiveProductRepository;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.IntStream;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class LiveProductServiceImpl implements LiveProductService {

  private static final int MIN_PRODUCTS = 1;
  private static final int MAX_PRODUCTS = 5;

  private final LiveProductRepository liveProductRepository;

  @Override
  public void register(UUID liveUuid, List<LiveProductCommand> products,
      LocalDateTime createdAt) {
    validateCount(products);
    validateNoDuplicateOption(products);
    liveProductRepository.saveAll(IntStream.range(0, products.size())
        .mapToObj(i -> new LiveProduct(liveUuid, products.get(i).productId(),
            products.get(i).productOptionId(), i, createdAt))
        .toList());
  }

  private void validateCount(List<LiveProductCommand> products) {
    if (products.size() < MIN_PRODUCTS || products.size() > MAX_PRODUCTS) {
      throw new BusinessException(CommonErrorCode.INVALID_INPUT);
    }
  }

  private void validateNoDuplicateOption(List<LiveProductCommand> products) {
    long distinct = products.stream().map(LiveProductCommand::productOptionId).distinct().count();
    if (distinct != products.size()) {
      throw new BusinessException(LiveProductErrorCode.DUPLICATE_LIVE_PRODUCT_OPTION);
    }
  }
}
