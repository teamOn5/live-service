package com.teamon5.livepick.media.infrastructure.local;

import java.nio.file.Path;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "media.storage.local")
public record LocalMediaStorageProperties(String path) {

  public Path rootPath() {
    return Path.of(path).toAbsolutePath().normalize();
  }
}
