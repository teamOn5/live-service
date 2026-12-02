package com.teamon5.livepick.media.infrastructure.repository;

import com.teamon5.livepick.media.domain.model.Media;
import com.teamon5.livepick.media.domain.repository.MediaRepository;
import com.teamon5.livepick.media.infrastructure.mysql.mapper.MediaEntityMapper;
import com.teamon5.livepick.media.infrastructure.mysql.repository.MediaJpaRepository;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class MediaRepositoryImpl implements MediaRepository {

  private final MediaJpaRepository mediaJpaRepository;

  @Override
  public Media save(Media media) {
    return MediaEntityMapper.toDomain(mediaJpaRepository.save(MediaEntityMapper.toEntity(media)));
  }

  @Override
  public List<Media> findAllByMediaUuids(Collection<UUID> mediaUuids) {
    return mediaJpaRepository.findAllByMediaUuidIn(mediaUuids).stream()
        .map(MediaEntityMapper::toDomain)
        .toList();
  }
}
