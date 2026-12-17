package com.plantarena.plants.presentation.web;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.UUID;


public record SubmitPlantRequest(
        @NotNull UUID assetId,
        @NotBlank @Size(min = 1, max = 100) String title) {
}
