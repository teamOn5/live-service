package com.teamon5.livepick.livestream.infrastructure.mysql.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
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
@Table(name = "live_streams")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class LiveStreamEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "live_uuid", nullable = false, unique = true, length = 36, updatable = false)
  private UUID liveUuid;

  @Column(name = "stream_key", length = 100)
  private String streamKey;

  @Column(name = "ingest_url")
  private String ingestUrl;

  @Column(name = "playback_url")
  private String playbackUrl;

  @Column(name = "chat_channel", length = 100)
  private String chatChannel;

  @Column(name = "ingest_checked_at")
  private LocalDateTime ingestCheckedAt;

  public LiveStreamEntity(Long id, UUID liveUuid, String streamKey, String ingestUrl,
      String playbackUrl, String chatChannel, LocalDateTime ingestCheckedAt) {
    this.id = id;
    this.liveUuid = liveUuid;
    this.streamKey = streamKey;
    this.ingestUrl = ingestUrl;
    this.playbackUrl = playbackUrl;
    this.chatChannel = chatChannel;
    this.ingestCheckedAt = ingestCheckedAt;
  }
}
