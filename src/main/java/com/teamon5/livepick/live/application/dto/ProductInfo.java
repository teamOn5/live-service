package com.teamon5.livepick.live.application.dto;

import java.util.UUID;

public record ProductInfo(
    UUID productUuid,
    UUID shopUuid,
    String productName,
    String imageUrl,
    String saleStatus,
    long minPrice,
    long maxPrice,
    UUID productOptionUuid,
    String optionName) {}
