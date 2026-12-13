package com.teamon5.livepick.media.infrastructure.s3;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;

@Configuration
@Profile({"dev", "prod", "s3"})
@EnableConfigurationProperties(S3MediaStorageProperties.class)
public class S3Config {

  // 자격 증명은 기본 체인으로 찾는다. 운영에서는 EC2 인스턴스에 붙인 IAM 역할을 쓴다.
  @Bean
  public S3Client s3Client(S3MediaStorageProperties properties) {
    return S3Client.builder().region(Region.of(properties.region())).build();
  }

  @Bean
  public S3Presigner s3Presigner(S3MediaStorageProperties properties) {
    return S3Presigner.builder().region(Region.of(properties.region())).build();
  }
}
