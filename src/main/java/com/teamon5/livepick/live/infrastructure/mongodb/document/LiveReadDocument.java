package com.teamon5.livepick.live.infrastructure.mongodb.document;

import com.teamon5.livepick.live.domain.enums.EnrichmentStatus;
import com.teamon5.livepick.live.domain.enums.LiveCancelReason;
import com.teamon5.livepick.live.domain.enums.LiveCategory;
import com.teamon5.livepick.live.domain.enums.LiveEndReason;
import com.teamon5.livepick.live.domain.enums.LiveStatus;
import com.teamon5.livepick.live.domain.model.LiveReadModel.Coupon;
import com.teamon5.livepick.live.domain.model.LiveReadModel.Host;
import com.teamon5.livepick.live.domain.model.LiveReadModel.MediaImage;
import com.teamon5.livepick.live.domain.model.LiveReadModel.Notice;
import com.teamon5.livepick.live.domain.model.LiveReadModel.Product;
import com.teamon5.livepick.live.domain.model.LiveReadModel.Replay;
import com.teamon5.livepick.live.domain.model.LiveReadModel.Shop;
import com.teamon5.livepick.live.domain.model.LiveReadModel.Stats;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Document(collection = "live_reads")
public record LiveReadDocument(
    @Id UUID liveUuid,
    LiveStatus status,
    LiveEndReason endReason,
    LiveCancelReason cancelReason,
    String title,
    String description,
    MediaImage thumbnail,
    LiveCategory category,
    List<String> hashtags,
    Instant scheduledStartAt,
    Instant scheduledEndAt,
    Instant autoCancelAt,
    Instant startedAt,
    Instant endedAt,
    Instant canceledAt,
    Shop shop,
    List<Host> hosts,
    List<Product> products,
    List<Coupon> coupons,
    boolean hasCoupon,
    boolean chatEnabled,
    String chatChannel,
    String playbackUrl,
    Notice notice,
    Replay replay,
    Stats stats,
    Long viewerCount,
    long reservationCount,
    boolean deleted,
    long version,
    String lastEventId,
    Instant createdAt,
    Instant updatedAt,
    EnrichmentStatus enrichmentStatus,
    Integer enrichmentAttempts) {}
