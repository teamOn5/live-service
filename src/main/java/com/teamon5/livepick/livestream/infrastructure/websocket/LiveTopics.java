package com.teamon5.livepick.livestream.infrastructure.websocket;

import java.util.Optional;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class LiveTopics {

  // Redis 채널 이름이 곧 STOMP 목적지다. 이 패턴으로 시청자·판매자 목적지를 모두 받는다.
  public static final String ALL_LIVES_PATTERN = "/topic/lives/*";

  private static final Pattern SELLER_TOPIC = Pattern.compile(
      "/topic/lives/([0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}"
          + "-[0-9a-fA-F]{12})/seller");

  private LiveTopics() {
  }

  public static String viewers(UUID liveUuid) {
    return "/topic/lives/" + liveUuid;
  }

  public static String seller(UUID liveUuid) {
    return viewers(liveUuid) + "/seller";
  }

  public static Optional<UUID> sellerLiveUuid(String destination) {
    if (destination == null) {
      return Optional.empty();
    }
    Matcher matcher = SELLER_TOPIC.matcher(destination);
    return matcher.matches() ? Optional.of(UUID.fromString(matcher.group(1))) : Optional.empty();
  }
}
