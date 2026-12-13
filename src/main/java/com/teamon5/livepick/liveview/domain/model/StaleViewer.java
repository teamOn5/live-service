package com.teamon5.livepick.liveview.domain.model;

import java.util.UUID;

// 하트비트가 끊긴 시청자. lastHeartbeatMillis는 마지막 하트비트 시각으로, 자동 퇴장 이벤트의 발생 시각이다.
public record StaleViewer(UUID userId, String deviceId, long lastHeartbeatMillis) {
}
