package com.teamon5.livepick.media.infrastructure.local;

import lombok.RequiredArgsConstructor;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
@Profile({"local", "test"})
@EnableConfigurationProperties(LocalMediaStorageProperties.class)
@RequiredArgsConstructor
public class LocalMediaStorageConfig implements WebMvcConfigurer {

  private final LocalMediaStorageProperties properties;

  @Override
  public void addResourceHandlers(ResourceHandlerRegistry registry) {
    registry.addResourceHandler(LocalMediaStorageClient.URL_PREFIX + "**")
        .addResourceLocations(properties.rootPath().toUri().toString());
  }
}
