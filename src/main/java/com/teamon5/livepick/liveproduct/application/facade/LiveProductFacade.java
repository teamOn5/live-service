package com.teamon5.livepick.liveproduct.application.facade;

import com.teamon5.livepick.live.application.service.LiveQueryService;
import com.teamon5.livepick.live.application.service.ShopPermissionService;
import com.teamon5.livepick.liveproduct.application.client.LiveProductLock;
import com.teamon5.livepick.liveproduct.application.dto.LiveProductCommand;
import com.teamon5.livepick.liveproduct.application.service.LiveProductService;
import com.teamon5.livepick.liveproduct.domain.model.LiveProduct;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

@Service
@RequiredArgsConstructor
public class LiveProductFacade {

  private final ShopPermissionService shopPermissionService;
  private final LiveProductLock liveProductLock;
  private final TransactionTemplate transactionTemplate;
  private final LiveQueryService liveQueryService;
  private final LiveProductService liveProductService;

  // 권한 확인은 외부 호출이라 락 밖에서 한다. 개수 제한·중복 검사부터 커밋까지는
  // 같은 라이브의 다른 상품 변경이 끼어들지 않도록 트랜잭션을 락 안에서 열고 닫는다.
  public List<LiveProduct> add(UUID shopId, UUID userId, UUID liveUuid,
      List<LiveProductCommand> products) {
    shopPermissionService.validateWritable(shopId, userId);
    return liveProductLock.execute(liveUuid, () -> transactionTemplate.execute(
        status -> addProducts(shopId, liveUuid, products)));
  }

  public void remove(UUID shopId, UUID userId, UUID liveUuid, UUID productOptionId) {
    shopPermissionService.validateWritable(shopId, userId);
    liveProductLock.execute(liveUuid, () -> transactionTemplate.execute(
        status -> removeProduct(shopId, liveUuid, productOptionId)));
  }

  private List<LiveProduct> addProducts(UUID shopId, UUID liveUuid,
      List<LiveProductCommand> products) {
    liveQueryService.requireEditable(liveUuid, shopId);
    return liveProductService.add(liveUuid, products);
  }

  private Void removeProduct(UUID shopId, UUID liveUuid, UUID productOptionId) {
    liveQueryService.requireEditable(liveUuid, shopId);
    liveProductService.remove(liveUuid, productOptionId);
    return null;
  }
}
