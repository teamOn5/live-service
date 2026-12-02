package com.teamon5.livepick.live.presentation.dto;

import com.teamon5.livepick.live.application.dto.LiveCreateCommand;
import com.teamon5.livepick.live.domain.enums.LiveCategory;
import com.teamon5.livepick.liveproduct.application.dto.LiveProductCommand;
import com.teamon5.livepick.media.application.dto.ImageUpload;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;
import org.springframework.web.multipart.MultipartFile;

public record SellerLiveCreateRequest(
    @NotBlank @Size(max = 20) String title,
    @Size(max = 100) String description,
    @NotNull LiveCategory category,
    @NotNull @Future OffsetDateTime scheduledStartAt,
    @NotNull OffsetDateTime scheduledEndAt,
    @NotEmpty @Size(max = 5) List<@NotNull @Valid Host> hosts,
    @Size(max = 5) List<@NotBlank @Size(max = 10) String> hashtags,
    @NotEmpty @Size(max = 5) List<@NotNull @Valid Product> products,
    @Size(max = 5) List<@NotNull UUID> couponIds) {

  private static final ZoneId LIVE_ZONE = ZoneId.of("Asia/Seoul");

  public record Host(@NotBlank @Size(max = 10) String nickname,
      @PositiveOrZero Integer profileImageIndex) {
  }

  public record Product(@NotNull UUID productId, @NotNull UUID productOptionId) {
  }

  public LiveCreateCommand toCommand(UUID shopId, UUID userId, MultipartFile thumbnail,
      List<MultipartFile> hostProfileImages) {
    return new LiveCreateCommand(shopId, userId, title, description, category,
        toImage(thumbnail),
        hosts.stream()
            .map(h -> new LiveCreateCommand.Host(h.nickname(), h.profileImageIndex()))
            .toList(),
        hostProfileImages == null
            ? List.of()
            : hostProfileImages.stream().map(SellerLiveCreateRequest::toImage).toList(),
        hashtags == null ? List.of() : hashtags,
        toLiveTime(scheduledStartAt), toLiveTime(scheduledEndAt),
        products.stream().map(p -> new LiveProductCommand(p.productId(), p.productOptionId()))
            .toList(),
        couponIds == null ? List.of() : couponIds);
  }

  private static ImageUpload toImage(MultipartFile file) {
    return new ImageUpload(file.getOriginalFilename(), file.getContentType(), file.getSize(),
        file);
  }

  private static LocalDateTime toLiveTime(OffsetDateTime time) {
    return time.atZoneSameInstant(LIVE_ZONE).toLocalDateTime();
  }
}
