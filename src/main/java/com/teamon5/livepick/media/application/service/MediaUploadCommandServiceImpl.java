package com.teamon5.livepick.media.application.service;

import com.msa.common.core.error.BusinessException;
import com.teamon5.livepick.media.application.client.MediaStorageClient;
import com.teamon5.livepick.media.application.dto.MediaCompleteResult;
import com.teamon5.livepick.media.application.dto.StoredObject;
import com.teamon5.livepick.media.application.dto.UploadUrlCommand;
import com.teamon5.livepick.media.application.dto.UploadUrlResult;
import com.teamon5.livepick.media.domain.enums.MediaPurpose;
import com.teamon5.livepick.media.domain.enums.MediaStatus;
import com.teamon5.livepick.media.domain.exception.MediaErrorCode;
import com.teamon5.livepick.media.domain.model.Media;
import com.teamon5.livepick.media.domain.model.UploadTicket;
import com.teamon5.livepick.media.domain.repository.MediaRepository;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class MediaUploadCommandServiceImpl implements MediaUploadCommandService {

  private static final ZoneId MEDIA_ZONE = ZoneId.of("Asia/Seoul");
  private static final String LIVE_THUMBNAIL_KEY_PREFIX = "lives/thumbnails/";
  private static final String HOST_PHOTO_KEY_PREFIX = "hosts/photos/";
  private static final Duration UPLOAD_VALIDITY = Duration.ofMinutes(5);
  private static final Pattern EXTENSION = Pattern.compile("\\.[A-Za-z0-9]{1,10}$");

  private final MediaRepository mediaRepository;
  private final MediaStorageClient mediaStorageClient;

  @Override
  @Transactional
  public UploadUrlResult issueUploadUrl(UUID userId, UploadUrlCommand command) {
    LocalDateTime now = LocalDateTime.now(MEDIA_ZONE);
    UUID uploadId = UUID.randomUUID();
    String objectKey = keyPrefixOf(command.purpose()) + UUID.randomUUID()
        + extensionOf(command.originalFileName());
    UploadTicket ticket = new UploadTicket(uploadId, userId, now.plus(UPLOAD_VALIDITY));

    mediaRepository.save(Media.createPending(command.purpose(), command.originalFileName(),
        objectKey, command.contentType(), command.fileSize(), ticket, now));
    String uploadUrl = mediaStorageClient.presignUpload(objectKey, command.contentType(),
        UPLOAD_VALIDITY);
    return new UploadUrlResult(uploadId, uploadUrl, objectKey, UPLOAD_VALIDITY.toSeconds(),
        Map.of("Content-Type", command.contentType()));
  }

  @Override
  @Transactional
  public MediaCompleteResult complete(UUID userId, UUID uploadId) {
    Media media = mediaRepository.findByUploadId(uploadId)
        .orElseThrow(() -> new BusinessException(MediaErrorCode.MEDIA_NOT_FOUND));
    UploadTicket ticket = media.getTicket();
    if (!ticket.isIssuedTo(userId)) {
      throw new BusinessException(MediaErrorCode.MEDIA_UPLOAD_FORBIDDEN);
    }
    if (media.getStatus() == MediaStatus.COMPLETED) {
      return MediaCompleteResult.from(media);
    }
    LocalDateTime now = LocalDateTime.now(MEDIA_ZONE);
    if (ticket.isExpiredAt(now)) {
      throw new BusinessException(MediaErrorCode.MEDIA_UPLOAD_EXPIRED);
    }
    verifyStoredObject(media);
    media.complete(mediaStorageClient.urlOf(media.getFileName()), now);
    return MediaCompleteResult.from(mediaRepository.save(media));
  }

  // 발급 당시 저장한 크기와 형식을 기준으로 실제 객체를 확인한다. 클라이언트가 보낸 값은 믿지 않는다.
  private void verifyStoredObject(Media media) {
    StoredObject object = mediaStorageClient.findObject(media.getFileName())
        .orElseThrow(() -> new BusinessException(MediaErrorCode.MEDIA_OBJECT_NOT_FOUND));
    if (!Objects.equals(object.size(), media.getFileSize())
        || !Objects.equals(object.contentType(), media.getFileType())) {
      throw new BusinessException(MediaErrorCode.MEDIA_OBJECT_MISMATCH);
    }
  }

  private String keyPrefixOf(MediaPurpose purpose) {
    return switch (purpose) {
      case LIVE_THUMBNAIL -> LIVE_THUMBNAIL_KEY_PREFIX;
      case HOST_PHOTO -> HOST_PHOTO_KEY_PREFIX;
    };
  }

  private String extensionOf(String fileName) {
    if (fileName == null) {
      return "";
    }
    Matcher matcher = EXTENSION.matcher(fileName);
    return matcher.find() ? matcher.group().toLowerCase() : "";
  }
}
