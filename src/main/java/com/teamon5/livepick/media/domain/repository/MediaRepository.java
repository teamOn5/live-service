package com.teamon5.livepick.media.domain.repository;

import com.teamon5.livepick.media.domain.model.Media;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface MediaRepository {

  Media save(Media media);

  List<Media> findAllById(Collection<Long> ids);

  List<Media> findAllByMediaUuids(Collection<UUID> mediaUuids);

  Optional<Media> findByUploadId(UUID uploadId);
}
