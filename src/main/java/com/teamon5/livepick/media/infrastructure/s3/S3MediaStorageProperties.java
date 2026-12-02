package com.teamon5.livepick.media.infrastructure.s3;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "media.storage.s3")
public record S3MediaStorageProperties(String bucket, String region) {
}
