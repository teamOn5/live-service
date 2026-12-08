package com.teamon5.livepick.liveproduct.presentation.dto;

import com.teamon5.livepick.liveproduct.domain.model.LiveProduct;
import java.util.List;
import java.util.UUID;

public record SellerLiveProductAddResponse(List<Product> products) {

  public record Product(UUID productId, UUID productOptionId, int displayOrder) {
  }

  public static SellerLiveProductAddResponse from(List<LiveProduct> products) {
    return new SellerLiveProductAddResponse(products.stream()
        .map(p -> new Product(p.getProductId(), p.getProductOptionId(), p.getDisplayOrder()))
        .toList());
  }
}
