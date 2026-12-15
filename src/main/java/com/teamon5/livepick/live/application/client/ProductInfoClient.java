package com.teamon5.livepick.live.application.client;

import com.teamon5.livepick.live.application.dto.ProductInfo;
import java.util.Optional;
import java.util.UUID;

public interface ProductInfoClient {

  // 상품이 없거나 노출되지 않으면 빈 값을 준다. 일시적인 외부 장애는 BusinessException으로 알린다.
  Optional<ProductInfo> findProduct(UUID productUuid, UUID productOptionUuid);
}
