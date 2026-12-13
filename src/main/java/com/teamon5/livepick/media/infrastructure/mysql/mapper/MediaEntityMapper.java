package com.teamon5.livepick.media.infrastructure.mysql.mapper;

import com.teamon5.livepick.media.domain.model.Media;
import com.teamon5.livepick.media.domain.model.MediaFile;
import com.teamon5.livepick.media.domain.model.UploadTicket;
import com.teamon5.livepick.media.infrastructure.mysql.entity.MediaEntity;

public final class MediaEntityMapper {

  private MediaEntityMapper() {
  }

  public static MediaEntity toEntity(Media media) {
    UploadTicket ticket = media.getTicket();
    return new MediaEntity(media.getId(), media.getMediaUuid(), media.getMediaType(),
        media.getPurpose(), media.getStatus(), media.getFullPath(), media.getName(),
        media.getFileName(), media.getFileType(), media.getFileSize(),
        ticket == null ? null : ticket.uploadId(),
        ticket == null ? null : ticket.uploaderId(),
        ticket == null ? null : ticket.expiresAt(),
        media.getCreatedAt(), media.getUpdatedAt());
  }

  public static Media toDomain(MediaEntity entity) {
    UploadTicket ticket = entity.getUploadId() == null ? null
        : new UploadTicket(entity.getUploadId(), entity.getUploaderId(), entity.getExpiresAt());
    return Media.restore(entity.getId(), entity.getMediaUuid(), entity.getMediaType(),
        entity.getPurpose(), entity.getStatus(), entity.getFullPath(), entity.getName(),
        new MediaFile(entity.getFileName(), entity.getFileType(), entity.getFileSize()),
        ticket, entity.getCreatedAt(), entity.getUpdatedAt());
  }
}
