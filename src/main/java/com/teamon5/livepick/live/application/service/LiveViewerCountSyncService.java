package com.teamon5.livepick.live.application.service;

public interface LiveViewerCountSyncService {

  // 읽기 모델의 viewerCount를 주기적으로 맞춘다.
  void syncReadModel();

  // 시청자와 판매자 토픽에 접속자 수를 계속 내려준다.
  void broadcast();
}
