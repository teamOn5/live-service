package com.teamon5.livepick.live.application.service;

import com.msa.common.core.error.BusinessException;
import com.teamon5.livepick.live.application.dto.LiveImagesResult;
import com.teamon5.livepick.live.application.dto.LiveImagesResult.HostImage;
import com.teamon5.livepick.live.domain.exception.LiveErrorCode;
import com.teamon5.livepick.live.domain.model.Live;
import com.teamon5.livepick.live.domain.model.LiveHost;
import com.teamon5.livepick.live.domain.repository.LiveRepository;
import com.teamon5.livepick.media.application.dto.MediaResult;
import com.teamon5.livepick.media.application.service.MediaQueryService;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class LiveImageQueryServiceImpl implements LiveImageQueryService {

  private final LiveRepository liveRepository;
  private final MediaQueryService mediaQueryService;

  @Override
  @Transactional(readOnly = true)
  public LiveImagesResult getImages(UUID liveUuid) {
    Live live = liveRepository.findByLiveUuid(liveUuid)
        .orElseThrow(() -> new BusinessException(LiveErrorCode.LIVE_NOT_FOUND));
    Map<Long, MediaResult> media = mediaQueryService.findAllById(mediaIds(live));
    List<HostImage> hosts = live.getHosts().stream()
        .map(host -> new HostImage(host.getName(), mediaOf(media, host.getImageMediaId())))
        .toList();
    return new LiveImagesResult(live.getLiveUuid(),
        mediaOf(media, live.getThumbnailMediaId()), hosts);
  }

  private List<Long> mediaIds(Live live) {
    return Stream.concat(Stream.of(live.getThumbnailMediaId()),
            live.getHosts().stream().map(LiveHost::getImageMediaId))
        .filter(Objects::nonNull)
        .toList();
  }

  private MediaResult mediaOf(Map<Long, MediaResult> media, Long mediaId) {
    return mediaId == null ? null : media.get(mediaId);
  }
}
