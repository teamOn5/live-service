package com.teamon5.livepick.live.infrastructure.client;

import java.util.UUID;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "product-service", contextId = "productFeignClient")
public interface ProductFeignClient {

  @GetMapping("/internal/v1/products/{productUuid}")
  ProductDetailResponse getProduct(@PathVariable("productUuid") UUID productUuid);
}
