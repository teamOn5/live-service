package com.teamon5.livepick.liveproduct.application.service;

import com.msa.common.core.error.BusinessException;
import com.msa.common.core.error.CommonErrorCode;
import com.teamon5.livepick.live.domain.exception.LiveErrorCode;
import com.teamon5.livepick.liveproduct.application.dto.LiveProductCommand;
import com.teamon5.livepick.liveproduct.domain.exception.LiveProductErrorCode;
import com.teamon5.livepick.liveproduct.domain.model.LiveProduct;
import com.teamon5.livepick.liveproduct.domain.repository.LiveProductRepository;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class LiveProductServiceImpl implements LiveProductService {

  private static final ZoneId LIVE_ZONE = ZoneId.of("Asia/Seoul");
  private static final int MIN_PRODUCTS = 1;
  private static final int MAX_PRODUCTS = 5;

  private final LiveProductRepository liveProductRepository;

  @Override
  public void register(UUID liveUuid, List<LiveProductCommand> products,
      LocalDateTime createdAt) {
    validateCount(products);
    validateNoDuplicateOption(products);
    liveProductRepository.saveAll(newProducts(liveUuid, products, 0, createdAt));
  }

  @Override
  public List<LiveProduct> add(UUID liveUuid, List<LiveProductCommand> products) {
    validateNoDuplicateOption(products);
    List<LiveProduct> linked = liveProductRepository.findByLiveUuid(liveUuid);
    validateAddableCount(linked, products);
    validateNotLinked(linked, products);
    List<LiveProduct> added = newProducts(liveUuid, products, nextDisplayOrder(linked),
        LocalDateTime.now(LIVE_ZONE));
    liveProductRepository.saveAll(added);
    // common-event 배포 전이라 LiveProductUpdated 이벤트 발행은 보류한다.
    // liveEventPublisher.publishLiveProductUpdated(liveUuid);
    return added;
  }

  @Override
  public void remove(UUID liveUuid, UUID productOptionId) {
    List<LiveProduct> linked = liveProductRepository.findByLiveUuid(liveUuid);
    LiveProduct target = findLinked(linked, productOptionId);
    validateNotLast(linked);
    liveProductRepository.delete(target);
    // common-event 배포 전이라 LiveProductUpdated 이벤트 발행은 보류한다.
    // liveEventPublisher.publishLiveProductUpdated(liveUuid);
  }

  private List<LiveProduct> newProducts(UUID liveUuid, List<LiveProductCommand> products,
      int startOrder, LocalDateTime createdAt) {
    return IntStream.range(0, products.size())
        .mapToObj(i -> new LiveProduct(liveUuid, products.get(i).productId(),
            products.get(i).productOptionId(), startOrder + i, createdAt))
        .toList();
  }

  // 삭제 후 번호를 다시 매기지 않으므로 빈 번호가 있어도 마지막 번호 뒤에 붙인다.
  private int nextDisplayOrder(List<LiveProduct> linked) {
    return linked.stream()
        .mapToInt(LiveProduct::getDisplayOrder)
        .max()
        .orElse(-1) + 1;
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

  private void validateAddableCount(List<LiveProduct> linked, List<LiveProductCommand> products) {
    if (linked.size() + products.size() > MAX_PRODUCTS) {
      throw new BusinessException(LiveProductErrorCode.LIVE_PRODUCT_LIMIT_EXCEEDED);
    }
  }

  private void validateNotLinked(List<LiveProduct> linked, List<LiveProductCommand> products) {
    Set<UUID> linkedOptions = linked.stream()
        .map(LiveProduct::getProductOptionId)
        .collect(Collectors.toSet());
    if (products.stream().map(LiveProductCommand::productOptionId)
        .anyMatch(linkedOptions::contains)) {
      throw new BusinessException(LiveErrorCode.DUPLICATE_LIVE_ITEM);
    }
  }

  private LiveProduct findLinked(List<LiveProduct> linked, UUID productOptionId) {
    return linked.stream()
        .filter(product -> product.getProductOptionId().equals(productOptionId))
        .findFirst()
        .orElseThrow(() -> new BusinessException(LiveProductErrorCode.LIVE_PRODUCT_NOT_FOUND));
  }

  private void validateNotLast(List<LiveProduct> linked) {
    if (linked.size() <= MIN_PRODUCTS) {
      throw new BusinessException(LiveProductErrorCode.LAST_LIVE_PRODUCT);
    }
  }
}
