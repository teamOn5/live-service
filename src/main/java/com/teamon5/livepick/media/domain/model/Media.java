package com.teamon5.livepick.media.domain.model;

import com.msa.common.core.error.BusinessException;
import com.msa.common.core.error.CommonErrorCode;
import com.teamon5.livepick.media.domain.enums.MediaType;
import com.teamon5.livepick.media.domain.exception.MediaErrorCode;
import java.time.LocalDateTime;
import java.util.Objects;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;

@Getter
public class Media {

  private static final long MAX_IMAGE_SIZE_BYTES = 10L * 1024 * 1024;
  private static final String IMAGE_TYPE_PREFIX = "image/";

  private Long id;
  private final UUID mediaUuid;
  private final MediaType mediaType;
  private final String fullPath;
  private final String name;
  @Getter(AccessLevel.NONE)
  private final MediaFile file;
  private final LocalDateTime createdAt;
  private LocalDateTime updatedAt;

  private Media(UUID mediaUuid, MediaType mediaType, String fullPath, String name,
      MediaFile file, LocalDateTime now) {
    this.mediaUuid = Objects.requireNonNull(mediaUuid);
    this.mediaType = Objects.requireNonNull(mediaType);
    this.fullPath = fullPath;
    this.name = Objects.requireNonNull(name);
    this.file = file;
    this.createdAt = Objects.requireNonNull(now);
    this.updatedAt = now;
  }

  public static Media create(MediaType mediaType, String fullPath, String name,
      String fileName, String fileType, Long fileSize, LocalDateTime now) {
    MediaFile file = new MediaFile(fileName, fileType, fileSize);
    if (mediaType == MediaType.IMAGE) {
      validateImage(fileType, fileSize);
    }
    return new Media(UUID.randomUUID(), mediaType, fullPath, name, file, now);
  }

  public static void validateImage(String fileType, Long fileSize) {
    if (fileSize == null || fileSize < 0) {
      throw new BusinessException(CommonErrorCode.INVALID_INPUT);
    }
    if (fileSize > MAX_IMAGE_SIZE_BYTES) {
      throw new BusinessException(MediaErrorCode.INVALID_MEDIA_FILE_SIZE);
    }
    if (fileType == null || !fileType.startsWith(IMAGE_TYPE_PREFIX)) {
      throw new BusinessException(MediaErrorCode.INVALID_MEDIA_FILE_TYPE);
    }
  }

  public static Media restore(Long id, UUID mediaUuid, MediaType mediaType, String fullPath,
      String name, String fileName, String fileType, Long fileSize, LocalDateTime createdAt,
      LocalDateTime updatedAt) {
    Media media = new Media(mediaUuid, mediaType, fullPath, name,
        new MediaFile(fileName, fileType, fileSize), createdAt);
    media.id = id;
    media.updatedAt = updatedAt;
    return media;
  }

  public String getFileName() {
    return file.fileName();
  }

  public String getFileType() {
    return file.fileType();
  }

  public Long getFileSize() {
    return file.fileSize();
  }
}
