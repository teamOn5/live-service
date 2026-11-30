package com.teamon5.livepick.media.infrastructure.mysql.entity;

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

  @Column(name = "full_path")
  private String fullPath;

  @Column(name = "name", nullable = false)
  private String name;

  @Column(name = "file_name")
  private String fileName;

  @Column(name = "file_type", length = 50)
  private String fileType;

  @Column(name = "file_size")
  private Long fileSize;

  @Column(name = "created_at", nullable = false, updatable = false)
  private LocalDateTime createdAt;

  @Column(name = "updated_at", nullable = false)
  private LocalDateTime updatedAt;

  public MediaEntity(Long id, UUID mediaUuid, MediaType mediaType, String fullPath, String name,
      String fileName, String fileType, Long fileSize, LocalDateTime createdAt,
      LocalDateTime updatedAt) {
    this.id = id;
    this.mediaUuid = mediaUuid;
    this.mediaType = mediaType;
    this.fullPath = fullPath;
    this.name = name;
    this.fileName = fileName;
    this.fileType = fileType;
    this.fileSize = fileSize;
    this.createdAt = createdAt;
    this.updatedAt = updatedAt;
  }
}
