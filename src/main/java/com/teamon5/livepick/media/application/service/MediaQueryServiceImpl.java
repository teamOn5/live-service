package com.teamon5.livepick.media.application.service;

import com.msa.common.core.error.BusinessException;
import com.teamon5.livepick.media.domain.exception.MediaErrorCode;
import com.teamon5.livepick.media.domain.model.Media;
import com.teamon5.livepick.media.domain.repository.MediaRepository;
import java.util.Collection;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class MediaQueryServiceImpl implements MediaQueryService {

  private final MediaRepository mediaRepository;

  @Override
  public Map<UUID, Long> getMediaIds(Collection<UUID> mediaUuids) {
    Set<UUID> uuids = Set.copyOf(mediaUuids);
    Map<UUID, Long> mediaIds = mediaRepository.findAllByMediaUuids(uuids).stream()
        .collect(Collectors.toMap(Media::getMediaUuid, Media::getId));
    if (mediaIds.size() != uuids.size()) {
      throw new BusinessException(MediaErrorCode.MEDIA_NOT_FOUND);
    }
    return mediaIds;
  }
}
