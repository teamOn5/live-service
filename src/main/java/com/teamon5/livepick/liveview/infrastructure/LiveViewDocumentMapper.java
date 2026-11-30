package com.teamon5.livepick.liveview.infrastructure;

import com.teamon5.livepick.liveview.domain.model.LiveAccessLog;
import com.teamon5.livepick.liveview.domain.model.UserLiveState;

final class LiveViewDocumentMapper {

  private LiveViewDocumentMapper() {
  }

  static UserLiveStateDocument toDocument(UserLiveState state) {
    return new UserLiveStateDocument(state.userUuid(), state.updatedAt());
  }

  static UserLiveState toDomain(UserLiveStateDocument document) {
    return new UserLiveState(document.userUuid(), document.updatedAt());
  }

  static LiveAccessLogDocument toDocument(LiveAccessLog log) {
    return new LiveAccessLogDocument(log.eventId(), log.liveUuid(), log.userUuid(),
        log.deviceId(), log.sessionUuid(), log.action(), log.leaveReason(), log.occurredAt(),
        log.createdAt());
  }

  static LiveAccessLog toDomain(LiveAccessLogDocument document) {
    return new LiveAccessLog(document.eventId(), document.liveUuid(), document.userUuid(),
        document.deviceId(), document.sessionUuid(), document.action(), document.leaveReason(),
        document.occurredAt(), document.createdAt());
  }
}
