package com.teamon5.livepick.media.infrastructure.mysql.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import com.teamon5.livepick.media.domain.enums.MediaType;
import com.teamon5.livepick.media.domain.model.Media;
import com.teamon5.livepick.media.infrastructure.mysql.entity.MediaEntity;
import java.time.LocalDateTime;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class MediaEntityMapperTest {

  private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 1, 9, 0);

  @Test
  void 미디어를_엔티티로_변환하면_파일_정보까지_옮겨진다() {
    Media media = Media.create(MediaType.IMAGE, "/lives/thumb", "a1b2.png", "thumb.png",
        "image/png", 2048L, NOW);

    MediaEntity entity = MediaEntityMapper.toEntity(media);

    assertThat(entity.getId()).isNull();
    assertThat(entity.getMediaUuid()).isEqualTo(media.getMediaUuid());
    assertThat(entity.getMediaType()).isEqualTo(MediaType.IMAGE);
    assertThat(entity.getFullPath()).isEqualTo("/lives/thumb");
    assertThat(entity.getName()).isEqualTo("a1b2.png");
    assertThat(entity.getFileName()).isEqualTo("thumb.png");
    assertThat(entity.getFileType()).isEqualTo("image/png");
    assertThat(entity.getFileSize()).isEqualTo(2048L);
    assertThat(entity.getUpdatedAt()).isEqualTo(NOW);
  }

  @Test
  void 엔티티를_도메인으로_복원하면_uuid와_수정_시각이_유지된다() {
    UUID mediaUuid = UUID.randomUUID();
    MediaEntity entity = new MediaEntity(4L, mediaUuid, MediaType.VIDEO, "/lives/vod",
        "v1.mp4", null, "video/mp4", null, NOW, NOW.plusHours(1));

    Media media = MediaEntityMapper.toDomain(entity);

    assertThat(media.getId()).isEqualTo(4L);
    assertThat(media.getMediaUuid()).isEqualTo(mediaUuid);
    assertThat(media.getMediaType()).isEqualTo(MediaType.VIDEO);
    assertThat(media.getFileSize()).isNull();
    assertThat(media.getCreatedAt()).isEqualTo(NOW);
    assertThat(media.getUpdatedAt()).isEqualTo(NOW.plusHours(1));
  }
}
