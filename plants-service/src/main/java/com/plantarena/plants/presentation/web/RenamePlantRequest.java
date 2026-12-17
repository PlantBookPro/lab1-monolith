package com.plantarena.plants.presentation.web;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;


public record RenamePlantRequest(@NotBlank @Size(min = 1, max = 100) String title) {
}
