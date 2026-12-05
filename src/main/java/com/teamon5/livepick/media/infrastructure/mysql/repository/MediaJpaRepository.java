package com.teamon5.livepick.media.infrastructure.mysql.repository;

import com.teamon5.livepick.media.infrastructure.mysql.entity.MediaEntity;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MediaJpaRepository extends JpaRepository<MediaEntity, Long> {

  Optional<MediaEntity> findByUploadId(UUID uploadId);

  List<MediaEntity> findAllByMediaUuidIn(Collection<UUID> mediaUuids);
}
