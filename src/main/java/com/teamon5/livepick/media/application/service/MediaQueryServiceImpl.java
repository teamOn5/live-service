package com.teamon5.livepick.media.application.service;

import com.msa.common.core.error.BusinessException;
import com.teamon5.livepick.media.application.dto.MediaResult;
import com.teamon5.livepick.media.domain.exception.MediaErrorCode;
import com.teamon5.livepick.media.domain.model.Media;
import com.teamon5.livepick.media.domain.repository.MediaRepository;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class MediaQueryServiceImpl implements MediaQueryService {

  private final MediaRepository mediaRepository;

  @Override
  @Transactional(readOnly = true)
  public Map<Long, MediaResult> findAllById(Collection<Long> ids) {
    return mediaRepository.findAllById(ids).stream()
        .map(MediaResult::from)
        .collect(Collectors.toMap(MediaResult::id, Function.identity()));
  }

  // 요청에 있는 미디어가 하나라도 없으면 404로 본다. 없는 미디어를 조용히 빼지 않는다.
  @Override
  @Transactional(readOnly = true)
  public Map<UUID, Long> findIdsByMediaIds(Collection<UUID> mediaIds) {
    List<Media> found = mediaRepository.findAllByMediaUuids(mediaIds);
    if (found.size() != mediaIds.stream().distinct().count()) {
      throw new BusinessException(MediaErrorCode.MEDIA_NOT_FOUND);
    }
    return found.stream().collect(Collectors.toMap(Media::getMediaUuid, Media::getId));
  }
}
