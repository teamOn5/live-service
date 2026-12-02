package com.teamon5.livepick.live.application.dto;

import com.msa.common.core.error.BusinessException;
import com.msa.common.core.error.CommonErrorCode;
import com.teamon5.livepick.live.domain.enums.LiveCategory;
import com.teamon5.livepick.liveproduct.application.dto.LiveProductCommand;
import com.teamon5.livepick.media.application.dto.ImageUpload;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

public record LiveCreateCommand(
    UUID shopId,
    UUID userId,
    String title,
    String description,
    LiveCategory category,
    ImageUpload thumbnail,
    List<Host> hosts,
    List<ImageUpload> hostProfileImages,
    List<String> hashtags,
    LocalDateTime scheduledStartAt,
    LocalDateTime scheduledEndAt,
    List<LiveProductCommand> products,
    List<UUID> couponIds) {

  public LiveCreateCommand {
    validateProfileImageIndexes(hosts, hostProfileImages);
  }

  // profileImageIndex는 hostProfileImages의 순번이다. 파일 하나를 두 호스트가 쓰거나
  // 어느 호스트에도 연결되지 않은 파일이 있으면 잘못된 요청으로 본다.
  private static void validateProfileImageIndexes(List<Host> hosts,
      List<ImageUpload> hostProfileImages) {
    List<Integer> indexes = hosts.stream()
        .map(Host::profileImageIndex)
        .filter(Objects::nonNull)
        .toList();
    boolean outOfRange = indexes.stream()
        .anyMatch(index -> index < 0 || index >= hostProfileImages.size());
    boolean duplicated = indexes.stream().distinct().count() != indexes.size();
    boolean unused = indexes.size() != hostProfileImages.size();
    if (outOfRange || duplicated || unused) {
      throw new BusinessException(CommonErrorCode.INVALID_INPUT);
    }
  }

  public record Host(String nickname, Integer profileImageIndex) {
  }
}
