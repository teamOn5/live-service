package com.teamon5.livepick.media.application.service;

import com.teamon5.livepick.media.application.dto.ImageUpload;
import com.teamon5.livepick.media.domain.enums.MediaType;
import com.teamon5.livepick.media.domain.model.Media;
import com.teamon5.livepick.media.domain.repository.MediaRepository;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

// 파일 저장소(로컬 폴더, S3) 연동 전까지 로컬·테스트에서만 쓰는 임시 구현이다.
// 파일은 저장하지 않고 미디어 정보만 남겨서 라이브 생성 흐름을 확인할 수 있게 한다.
@Service
@Profile({"local", "test"})
@RequiredArgsConstructor
public class MediaCommandServiceImpl implements MediaCommandService {

  private static final ZoneId MEDIA_ZONE = ZoneId.of("Asia/Seoul");

  private final MediaRepository mediaRepository;

  @Override
  public List<Long> createImages(List<ImageUpload> images) {
    LocalDateTime now = LocalDateTime.now(MEDIA_ZONE);
    return images.stream()
        .map(image -> mediaRepository.save(toMedia(image, now)).getId())
        .toList();
  }

  private Media toMedia(ImageUpload image, LocalDateTime now) {
    return Media.create(MediaType.IMAGE, null, image.fileName(), image.fileName(),
        image.contentType(), image.size(), now);
  }
}
