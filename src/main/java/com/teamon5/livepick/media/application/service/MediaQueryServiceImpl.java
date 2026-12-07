package com.teamon5.livepick.media.application.service;

import com.msa.common.core.error.BusinessException;
import com.teamon5.livepick.media.application.client.MediaStorageClient;
import com.teamon5.livepick.media.application.dto.MediaResult;
import com.teamon5.livepick.media.domain.enums.MediaStatus;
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
  private final MediaStorageClient mediaStorageClient;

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

  // 완료되지 않은 미디어는 파일을 내려주지 않는다. 만료 시간은 스토리지 설정을 따른다.
  @Override
  @Transactional(readOnly = true)
  public String findDownloadUrl(UUID mediaId) {
    Media media = mediaRepository.findAllByMediaUuids(List.of(mediaId)).stream()
        .findFirst()
        .filter(found -> found.getStatus() == MediaStatus.COMPLETED)
        .orElseThrow(() -> new BusinessException(MediaErrorCode.MEDIA_NOT_FOUND));
    return mediaStorageClient.presignDownload(media.getFileName());
  }
}
