package com.teamon5.livepick.media.infrastructure.mysql.entity;

import com.teamon5.livepick.media.domain.enums.MediaPurpose;
import com.teamon5.livepick.media.domain.enums.MediaStatus;
import com.teamon5.livepick.media.domain.enums.MediaType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "live_media")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class MediaEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "media_uuid", nullable = false, unique = true, length = 36, updatable = false)
  private UUID mediaUuid;

  @Enumerated(EnumType.STRING)
  @Column(name = "media_type", nullable = false, length = 20)
  private MediaType mediaType;

  @Enumerated(EnumType.STRING)
  @Column(name = "purpose", nullable = false, length = 30)
  private MediaPurpose purpose;

  @Enumerated(EnumType.STRING)
  @Column(name = "status", nullable = false, length = 20)
  private MediaStatus status;

  @Column(name = "full_path")
  private String fullPath;

  @Column(name = "original_file_name", nullable = false)
  private String name;

  @Column(name = "object_key")
  private String fileName;

  @Column(name = "content_type", length = 50)
  private String fileType;

  @Column(name = "file_size")
  private Long fileSize;

  @Column(name = "upload_id", unique = true, length = 36)
  private UUID uploadId;

  @Column(name = "uploader_id", length = 36)
  private UUID uploaderId;

  @Column(name = "expires_at")
  private LocalDateTime expiresAt;

  @Column(name = "created_at", nullable = false, updatable = false)
  private LocalDateTime createdAt;

  @Column(name = "updated_at", nullable = false)
  private LocalDateTime updatedAt;

  public MediaEntity(Long id, UUID mediaUuid, MediaType mediaType, MediaPurpose purpose,
      MediaStatus status, String fullPath, String name, String fileName, String fileType,
      Long fileSize, UUID uploadId, UUID uploaderId, LocalDateTime expiresAt,
      LocalDateTime createdAt, LocalDateTime updatedAt) {
    this.id = id;
    this.mediaUuid = mediaUuid;
    this.mediaType = mediaType;
    this.purpose = purpose;
    this.status = status;
    this.fullPath = fullPath;
    this.name = name;
    this.fileName = fileName;
    this.fileType = fileType;
    this.fileSize = fileSize;
    this.uploadId = uploadId;
    this.uploaderId = uploaderId;
    this.expiresAt = expiresAt;
    this.createdAt = createdAt;
    this.updatedAt = updatedAt;
  }
}
