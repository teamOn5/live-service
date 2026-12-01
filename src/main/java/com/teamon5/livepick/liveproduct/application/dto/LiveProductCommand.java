package com.teamon5.livepick.liveproduct.application.dto;

import java.util.UUID;

public record LiveProductCommand(UUID productId, UUID productOptionId) {
}
