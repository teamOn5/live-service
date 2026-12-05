package com.teamon5.livepick.media.domain.model;

import com.msa.common.core.error.BusinessException;
import com.msa.common.core.error.CommonErrorCode;
import com.teamon5.livepick.media.domain.enums.MediaPurpose;
import com.teamon5.livepick.media.domain.enums.MediaStatus;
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
  private final MediaPurpose purpose;
  private MediaStatus status;
  private String fullPath;
  private final String name;
  @Getter(AccessLevel.NONE)
  private final MediaFile file;
  private final UploadTicket ticket;
  private final LocalDateTime createdAt;
  private LocalDateTime updatedAt;

  private Media(UUID mediaUuid, MediaType mediaType, MediaPurpose purpose, MediaStatus status,
      String fullPath, String name, MediaFile file, UploadTicket ticket, LocalDateTime now) {
    this.mediaUuid = Objects.requireNonNull(mediaUuid);
    this.mediaType = Objects.requireNonNull(mediaType);
    this.purpose = Objects.requireNonNull(purpose);
    this.status = Objects.requireNonNull(status);
    this.fullPath = fullPath;
    this.name = Objects.requireNonNull(name);
    this.file = file;
    this.ticket = ticket;
    this.createdAt = Objects.requireNonNull(now);
    this.updatedAt = now;
  }

  public static Media create(MediaType mediaType, String fullPath, String name,
      String fileName, String fileType, Long fileSize, LocalDateTime now) {
    MediaFile file = new MediaFile(fileName, fileType, fileSize);
    if (mediaType == MediaType.IMAGE) {
      validateImage(fileType, fileSize);
    }
    return new Media(UUID.randomUUID(), mediaType, MediaPurpose.LIVE_THUMBNAIL,
        MediaStatus.COMPLETED, fullPath, name, file, null, now);
  }

  public static Media createPending(MediaPurpose purpose, String name, String objectKey,
      String contentType, Long fileSize, UploadTicket ticket, LocalDateTime now) {
    validateImage(contentType, fileSize);
    return new Media(UUID.randomUUID(), MediaType.IMAGE, purpose, MediaStatus.PENDING, null,
        name, new MediaFile(objectKey, contentType, fileSize), Objects.requireNonNull(ticket),
        now);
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

  public void complete(String fullPath, LocalDateTime now) {
    this.fullPath = Objects.requireNonNull(fullPath);
    this.status = MediaStatus.COMPLETED;
    this.updatedAt = now;
  }

  public static Media restore(Long id, UUID mediaUuid, MediaType mediaType,
      MediaPurpose purpose, MediaStatus status, String fullPath, String name, MediaFile file,
      UploadTicket ticket, LocalDateTime createdAt, LocalDateTime updatedAt) {
    Media media = new Media(mediaUuid, mediaType, purpose, status, fullPath, name, file, ticket,
        createdAt);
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
