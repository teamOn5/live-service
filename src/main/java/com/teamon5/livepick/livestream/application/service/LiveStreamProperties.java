package com.teamon5.livepick.livestream.application.service;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("live.stream")
public record LiveStreamProperties(String ingestUrl, String playbackUrl,
    String previewPlaybackUrl, String relayUrl, String callbackToken) {
}
