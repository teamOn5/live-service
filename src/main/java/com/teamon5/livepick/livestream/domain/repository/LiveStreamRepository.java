package com.teamon5.livepick.livestream.domain.repository;

import com.teamon5.livepick.livestream.domain.model.LiveStream;

public interface LiveStreamRepository {

  void save(LiveStream stream);
}
