package com.teamon5.livepick.liveview.domain.repository;

import com.teamon5.livepick.liveview.domain.model.LiveAccessLog;

public interface LiveAccessLogRepository {

  // 같은 이벤트 ID가 이미 있으면 다시 쓰지 않는다. 컨슈머 재전송에 대비한다.
  void append(LiveAccessLog log);
}
