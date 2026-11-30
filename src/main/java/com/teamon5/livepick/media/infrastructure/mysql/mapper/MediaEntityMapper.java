package com.teamon5.livepick.media.infrastructure.mysql.mapper;

import com.teamon5.livepick.media.domain.model.Media;
import com.teamon5.livepick.media.infrastructure.mysql.entity.MediaEntity;

public final class MediaEntityMapper {

  private MediaEntityMapper() {
  }

  public static MediaEntity toEntity(Media media) {
    return new MediaEntity(media.getId(), media.getMediaUuid(), media.getMediaType(),
        media.getFullPath(), media.getName(), media.getFileName(), media.getFileType(),
        media.getFileSize(), media.getCreatedAt(), media.getUpdatedAt());
  }

  public static Media toDomain(MediaEntity entity) {
    return Media.restore(entity.getId(), entity.getMediaUuid(), entity.getMediaType(),
        entity.getFullPath(), entity.getName(), entity.getFileName(), entity.getFileType(),
        entity.getFileSize(), entity.getCreatedAt(), entity.getUpdatedAt());
  }
}
