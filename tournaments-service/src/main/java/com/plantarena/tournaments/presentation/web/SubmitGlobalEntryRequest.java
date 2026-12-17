package com.plantarena.tournaments.presentation.web;

import jakarta.validation.constraints.NotNull;
import java.util.UUID;


public record SubmitGlobalEntryRequest(@NotNull UUID plantId) {
}
