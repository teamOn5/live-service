package com.teamon5.livepick.live.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.msa.common.core.error.BusinessException;
import com.teamon5.livepick.live.domain.enums.LiveCategory;
import com.teamon5.livepick.live.domain.exception.LiveErrorCode;
import com.teamon5.livepick.live.domain.model.Live;
import com.teamon5.livepick.live.domain.model.LiveHashtag;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class LiveUpdateTest {

  private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 1, 10, 0);

  @Test
  void 방송_대기_상태가_아니면_수정할_수_없다() {
    Live live = createLive();
    live.start(NOW);

    assertThatThrownBy(() -> live.checkEditable(null))
        .isInstanceOf(BusinessException.class)
        .extracting("errorCode")
        .isEqualTo(LiveErrorCode.INVALID_LIVE_STATUS_TRANSITION);
  }

  @Test
  void 보낸_버전이_현재_버전과_다르면_충돌이다() {
    Live live = createLive();

    assertThatThrownBy(() -> live.checkEditable(1L))
        .isInstanceOf(BusinessException.class)
        .extracting("errorCode")
        .isEqualTo(LiveErrorCode.LIVE_VERSION_CONFLICT);
  }

  @Test
  void 값이_없는_항목은_그대로_두고_보낸_항목만_바꾼다() {
    Live live = createLive();

    live.update("새 제목", null, null, null, null, null, NOW);

    assertThat(live.getTitle()).isEqualTo("새 제목");
    assertThat(live.getDescription()).isEqualTo("설명");
    assertThat(live.getCategory()).isEqualTo(LiveCategory.FASHION);
    assertThat(live.getThumbnailMediaId()).isEqualTo(1L);
  }

  @Test
  void 해시태그를_보내면_기존_해시태그를_전부_교체한다() {
    Live live = createLive();
    live.addHashtag("니트");

    live.update(null, null, null, null, List.of("코트"), null, NOW);

    assertThat(live.getHashtags()).extracting(LiveHashtag::getTag).containsExactly("코트");
  }

  @Test
  void 제목이_20자를_넘으면_예외() {
    Live live = createLive();

    assertThatThrownBy(() -> live.update("가".repeat(21), null, null, null, null, null, NOW))
        .isInstanceOf(BusinessException.class)
        .extracting("errorCode")
        .isEqualTo(LiveErrorCode.INVALID_LIVE_TITLE);
  }

  private Live createLive() {
    return Live.create(UUID.randomUUID(), UUID.randomUUID(), LiveCategory.FASHION, 1L,
        "겨울 니트", "설명", NOW.plusHours(1), NOW.plusHours(2), NOW);
  }
}
