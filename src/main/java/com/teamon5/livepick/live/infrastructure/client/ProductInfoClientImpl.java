package com.teamon5.livepick.live.infrastructure.client;

import com.msa.common.core.error.BusinessException;
import com.msa.common.core.error.CommonErrorCode;
import com.teamon5.livepick.live.application.client.ProductInfoClient;
import com.teamon5.livepick.live.application.dto.ProductInfo;
import feign.FeignException;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ProductInfoClientImpl implements ProductInfoClient {

  private final ProductFeignClient productFeignClient;

  @Override
  public Optional<ProductInfo> findProduct(UUID productUuid, UUID productOptionUuid) {
    try {
      return Optional.ofNullable(productFeignClient.getProduct(productUuid, productOptionUuid))
          .map(body -> new ProductInfo(body.productUuid(), body.shopUuid(), body.productName(),
              body.representativeImageUrl(), body.saleStatus(), body.minPrice(), body.maxPrice(),
              body.productOptionUuid(), body.optionName()));
    } catch (FeignException.NotFound e) {
      return Optional.empty();
    } catch (FeignException e) {
      throw new BusinessException(CommonErrorCode.EXTERNAL_SERVICE_ERROR, e);
    }
  }
}
