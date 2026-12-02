package com.teamon5.livepick.media.infrastructure.repository;

import com.teamon5.livepick.media.domain.model.Media;
import com.teamon5.livepick.media.domain.repository.MediaRepository;
import com.teamon5.livepick.media.infrastructure.mysql.mapper.MediaEntityMapper;
import com.teamon5.livepick.media.infrastructure.mysql.repository.MediaJpaRepository;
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
}
