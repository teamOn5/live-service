package com.teamon5.livepick.livereservation.presentation.dto;

import java.util.List;
import java.util.UUID;

public record InternalLiveReservedUsersResponse(
    UUID liveId,
    List<UUID> userIds) {
}
