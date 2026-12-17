package com.plantarena.feed.presentation.web;

import java.util.UUID;


public record OwnerResponse(UUID userId, String displayName) {
}
