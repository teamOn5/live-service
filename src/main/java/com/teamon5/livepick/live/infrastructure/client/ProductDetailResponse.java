package com.teamon5.livepick.live.infrastructure.client;

import java.util.UUID;

// product-service 내부 상품 조회 응답. 옵션은 한 개라서 옵션 ID와 옵션명을 상품 응답에 함께 받는다.
public record ProductDetailResponse(
    UUID productUuid,
    UUID shopUuid,
    String productName,
    String representativeImageUrl,
    String saleStatus,
    long minPrice,
    long maxPrice,
    UUID productOptionUuid,
    String optionName) {}
