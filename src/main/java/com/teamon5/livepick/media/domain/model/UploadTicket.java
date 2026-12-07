package com.teamon5.livepick.media.domain.model;

import java.time.LocalDateTime;
import java.util.Objects;
import java.util.UUID;

public record UploadTicket(UUID uploadId, UUID uploaderId, LocalDateTime expiresAt) {

  public UploadTicket {
    Objects.requireNonNull(uploadId);
    Objects.requireNonNull(uploaderId);
    Objects.requireNonNull(expiresAt);
  }

  public boolean isIssuedTo(UUID userId) {
    return uploaderId.equals(userId);
  }

  public boolean isExpiredAt(LocalDateTime now) {
    return now.isAfter(expiresAt);
  }
}
