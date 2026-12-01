package com.teamon5.livepick.live.presentation.dto;

import com.teamon5.livepick.live.application.dto.SellerLiveStatusCountCondition;
import com.teamon5.livepick.live.domain.enums.LiveCategory;
import io.swagger.v3.oas.annotations.Parameter;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.UUID;
import org.springframework.web.bind.annotation.BindParam;

public record SellerLiveStatusCountRequest(
    @Parameter(name = "shop_id", required = true, description = "쇼핑몰 ID")
    @BindParam("shop_id") @NotNull UUID shopId,
    LiveCategory category,
    @Size(max = 20) String keyword) {

  public SellerLiveStatusCountCondition toCondition() {
    return new SellerLiveStatusCountCondition(shopId, category, normalizeKeyword(keyword));
  }

  private static String normalizeKeyword(String value) {
    return value == null || value.isBlank() ? null : value.strip();
  }
}
