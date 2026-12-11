package com.teamon5.livepick.live.infrastructure.mongodb.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import com.teamon5.livepick.live.domain.enums.EnrichmentStatus;
import com.teamon5.livepick.live.domain.enums.LiveCategory;
import com.teamon5.livepick.live.domain.enums.LiveStatus;
import com.teamon5.livepick.live.domain.enums.ShopStatus;
import com.teamon5.livepick.live.domain.model.LiveReadModel;
import com.teamon5.livepick.live.domain.model.LiveReadModel.Coupon;
import com.teamon5.livepick.live.domain.model.LiveReadModel.Host;
import com.teamon5.livepick.live.domain.model.LiveReadModel.MediaImage;
import com.teamon5.livepick.live.domain.model.LiveReadModel.Notice;
import com.teamon5.livepick.live.domain.model.LiveReadModel.Product;
import com.teamon5.livepick.live.domain.model.LiveReadModel.Replay;
import com.teamon5.livepick.live.domain.model.LiveReadModel.Shop;
import com.teamon5.livepick.live.domain.model.LiveReadModel.Stats;
import com.teamon5.livepick.live.infrastructure.mongodb.document.LiveReadDocument;
import com.teamon5.livepick.livecoupon.domain.enums.DiscountType;
import com.teamon5.livepick.livereplay.domain.enums.ReplayStatus;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class LiveReadDocumentMapperTest {

  private static final Instant NOW = Instant.parse("2026-12-01T11:00:00Z");

  @Test
  void 읽기_모델을_Document로_변환하면_식별자와_중첩_값이_옮겨진다() {
    LiveReadModel model = createModel();

    LiveReadDocument document = LiveReadDocumentMapper.toDocument(model);

    assertThat(document.liveUuid()).isEqualTo(model.liveUuid());
    assertThat(document.status()).isEqualTo(LiveStatus.RUNNING);
    assertThat(document.shop()).isEqualTo(model.shop());
    assertThat(document.products()).isEqualTo(model.products());
    assertThat(document.coupons()).isEqualTo(model.coupons());
    assertThat(document.version()).isEqualTo(7L);
  }

  @Test
  void Document를_도메인으로_복원하면_원래_읽기_모델과_같다() {
    LiveReadModel model = createModel();

    LiveReadModel restored = LiveReadDocumentMapper.toDomain(
        LiveReadDocumentMapper.toDocument(model));

    assertThat(restored).isEqualTo(model);
  }

  @Test
  void 시청자_수가_없는_Document는_0으로_복원한다() {
    LiveReadDocument document = LiveReadDocumentMapper.toDocument(createModel());
    LiveReadDocument withoutViewerCount = new LiveReadDocument(document.liveUuid(),
        document.status(), document.endReason(), document.cancelReason(), document.title(),
        document.description(), document.thumbnail(), document.category(), document.hashtags(),
        document.scheduledStartAt(), document.scheduledEndAt(), document.autoCancelAt(),
        document.startedAt(), document.endedAt(), document.canceledAt(), document.shop(),
        document.hosts(), document.products(), document.coupons(), document.hasCoupon(),
        document.chatEnabled(), document.chatChannel(), document.playbackUrl(),
        document.notice(), document.replay(), document.stats(), null,
        document.reservationCount(), document.deleted(), document.version(),
        document.lastEventId(), document.createdAt(), document.updatedAt(),
        document.enrichmentStatus(), document.enrichmentAttempts());

    assertThat(LiveReadDocumentMapper.toDomain(withoutViewerCount).viewerCount()).isZero();
  }

  @Test
  void 보강_필드가_없는_Document는_COMPLETED와_0회로_복원한다() {
    LiveReadDocument document = LiveReadDocumentMapper.toDocument(createModel());
    LiveReadDocument legacy = new LiveReadDocument(document.liveUuid(),
        document.status(), document.endReason(), document.cancelReason(), document.title(),
        document.description(), document.thumbnail(), document.category(), document.hashtags(),
        document.scheduledStartAt(), document.scheduledEndAt(), document.autoCancelAt(),
        document.startedAt(), document.endedAt(), document.canceledAt(), document.shop(),
        document.hosts(), document.products(), document.coupons(), document.hasCoupon(),
        document.chatEnabled(), document.chatChannel(), document.playbackUrl(),
        document.notice(), document.replay(), document.stats(), document.viewerCount(),
        document.reservationCount(), document.deleted(), document.version(),
        document.lastEventId(), document.createdAt(), document.updatedAt(), null, null);

    LiveReadModel restored = LiveReadDocumentMapper.toDomain(legacy);

    assertThat(restored.enrichmentStatus()).isEqualTo(EnrichmentStatus.COMPLETED);
    assertThat(restored.enrichmentAttempts()).isZero();
  }

  private LiveReadModel createModel() {
    MediaImage image = new MediaImage(UUID.randomUUID(), "https://cdn/thumb.png");
    return new LiveReadModel(UUID.randomUUID(), LiveStatus.RUNNING, null, null,
        "겨울 니트 특가", "신상 니트 소개", image, LiveCategory.FASHION,
        List.of("니트", "겨울"), NOW, NOW.plusSeconds(3600), NOW.plusSeconds(600),
        NOW.plusSeconds(60), null, null,
        new Shop(UUID.randomUUID(), "니트공방", "https://cdn/logo.png", ShopStatus.ACTIVE),
        List.of(new Host("유진", image, 1)),
        List.of(new Product(UUID.randomUUID(), UUID.randomUUID(), "케이블 니트", "베이지 / M",
            "https://cdn/p1.png", 49900L, 30, 34930L, 1)),
        List.of(new Coupon(UUID.randomUUID(), "라이브 한정", DiscountType.AMOUNT, 3000L, null, 30000L,
            NOW.plusSeconds(86400), 1000, true, NOW.plusSeconds(1200))),
        true, true, "live:chat:1", "https://play/index.m3u8",
        new Notice("무료배송", NOW.plusSeconds(900)), new Replay(ReplayStatus.PROCESSING, null,
            null), new Stats(null, null), 2410L, 128L, false, 7L, "evt-7", NOW,
        NOW.plusSeconds(1200));
  }
}
