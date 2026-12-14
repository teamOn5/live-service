package com.teamon5.livepick.live.application.service;

import java.time.LocalDateTime;

public interface LiveExpirationService {

  void expireLives(LocalDateTime now);
}
