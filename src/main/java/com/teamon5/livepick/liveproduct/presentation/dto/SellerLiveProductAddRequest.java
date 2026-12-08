package com.teamon5.livepick.liveproduct.presentation.dto;

import com.teamon5.livepick.liveproduct.application.dto.LiveProductCommand;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.UUID;

public record SellerLiveProductAddRequest(
    @NotEmpty @Size(max = 5) List<@NotNull @Valid Product> products) {

  public record Product(@NotNull UUID productId, @NotNull UUID productOptionId) {
  }

  public List<LiveProductCommand> toCommands() {
    return products.stream()
        .map(p -> new LiveProductCommand(p.productId(), p.productOptionId()))
        .toList();
  }
}
