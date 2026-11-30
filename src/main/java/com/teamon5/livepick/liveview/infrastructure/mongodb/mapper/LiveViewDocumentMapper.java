package com.teamon5.livepick.liveview.infrastructure.mongodb.mapper;

import com.teamon5.livepick.liveview.domain.model.LiveAccessLog;
import com.teamon5.livepick.liveview.domain.model.UserLiveState;
import com.teamon5.livepick.liveview.infrastructure.mongodb.document.LiveAccessLogDocument;
import com.teamon5.livepick.liveview.infrastructure.mongodb.document.UserLiveStateDocument;

public final class LiveViewDocumentMapper {

  private LiveViewDocumentMapper() {
  }

  public static UserLiveStateDocument toDocument(UserLiveState state) {
    return new UserLiveStateDocument(state.userUuid(), state.updatedAt());
  }

  public static UserLiveState toDomain(UserLiveStateDocument document) {
    return new UserLiveState(document.userUuid(), document.updatedAt());
  }

  public static LiveAccessLogDocument toDocument(LiveAccessLog log) {
    return new LiveAccessLogDocument(log.eventId(), log.liveUuid(), log.userUuid(),
        log.deviceId(), log.sessionUuid(), log.action(), log.leaveReason(), log.occurredAt(),
        log.createdAt());
  }

  public static LiveAccessLog toDomain(LiveAccessLogDocument document) {
    return new LiveAccessLog(document.eventId(), document.liveUuid(), document.userUuid(),
        document.deviceId(), document.sessionUuid(), document.action(), document.leaveReason(),
        document.occurredAt(), document.createdAt());
  }
}
