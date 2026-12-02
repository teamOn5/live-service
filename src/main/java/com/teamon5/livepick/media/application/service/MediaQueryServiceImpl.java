package com.teamon5.livepick.media.application.service;

import com.teamon5.livepick.media.application.dto.MediaResult;
import com.teamon5.livepick.media.domain.repository.MediaRepository;
import java.util.Collection;
import java.util.Map;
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
}
