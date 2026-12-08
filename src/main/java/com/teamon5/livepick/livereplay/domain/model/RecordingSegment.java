package com.teamon5.livepick.livereplay.domain.model;

import com.msa.common.core.error.BusinessException;
import com.msa.common.core.error.CommonErrorCode;
import java.time.LocalDateTime;
import java.util.Objects;
import java.util.UUID;
import lombok.Getter;

@Getter
public class RecordingSegment {

  private final UUID liveUuid;
  private final String filePath;
  private final LocalDateTime recordedAt;

  private RecordingSegment(UUID liveUuid, String filePath, LocalDateTime recordedAt) {
    this.liveUuid = Objects.requireNonNull(liveUuid);
    this.filePath = filePath;
    this.recordedAt = Objects.requireNonNull(recordedAt);
  }

  public static RecordingSegment create(UUID liveUuid, String filePath, LocalDateTime recordedAt) {
    if (filePath == null || filePath.isBlank()) {
      throw new BusinessException(CommonErrorCode.INVALID_INPUT);
    }
    return new RecordingSegment(liveUuid, filePath, recordedAt);
  }
}
