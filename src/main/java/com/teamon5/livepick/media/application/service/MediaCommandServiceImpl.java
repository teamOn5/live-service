package com.teamon5.livepick.media.application.service;

import com.teamon5.livepick.media.application.client.MediaStorageClient;
import com.teamon5.livepick.media.application.dto.ImageUpload;
import com.teamon5.livepick.media.domain.enums.MediaType;
import com.teamon5.livepick.media.domain.model.Media;
import com.teamon5.livepick.media.domain.repository.MediaRepository;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@Slf4j
@Service
@RequiredArgsConstructor
public class MediaCommandServiceImpl implements MediaCommandService {

  private static final ZoneId MEDIA_ZONE = ZoneId.of("Asia/Seoul");
  private static final String IMAGE_KEY_PREFIX = "lives/images/";
  private static final Pattern EXTENSION = Pattern.compile("\\.[A-Za-z0-9]{1,10}$");

  private final MediaRepository mediaRepository;
  private final MediaStorageClient mediaStorageClient;

  @Override
  @Transactional
  public List<Long> createImages(List<ImageUpload> images) {
    images.forEach(image -> Media.validateImage(image.contentType(), image.size()));
    LocalDateTime now = LocalDateTime.now(MEDIA_ZONE);
    return images.stream()
        .map(image -> mediaRepository.save(store(image, now)).getId())
        .toList();
  }

  private Media store(ImageUpload image, LocalDateTime now) {
    String key = newKey(image.fileName());
    String url = mediaStorageClient.upload(image, key);
    deleteOnRollback(key);
    return Media.create(MediaType.IMAGE, url, image.fileName(), key, image.contentType(),
        image.size(), now);
  }

  private String newKey(String fileName) {
    return IMAGE_KEY_PREFIX + UUID.randomUUID() + extensionOf(fileName);
  }

  private String extensionOf(String fileName) {
    if (fileName == null) {
      return "";
    }
    Matcher matcher = EXTENSION.matcher(fileName);
    return matcher.find() ? matcher.group().toLowerCase() : "";
  }

  // 업로드한 뒤 미디어 저장이나 이후 단계, 커밋이 실패하면 어디에도 연결되지 않은 파일이 남으므로
  // 트랜잭션이 커밋되지 않고 끝나면 올린 파일을 지운다.
  private void deleteOnRollback(String key) {
    TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
      @Override
      public void afterCompletion(int status) {
        if (status != STATUS_COMMITTED) {
          delete(key);
        }
      }
    });
  }

  private void delete(String key) {
    try {
      mediaStorageClient.delete(key);
    } catch (RuntimeException e) {
      log.warn("업로드한 이미지를 삭제하지 못했습니다. key={}", key, e);
    }
  }
}
