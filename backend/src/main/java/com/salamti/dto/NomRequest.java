package com.salamti.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record NomRequest(
        @NotBlank(message = "Le nom est obligatoire") @Size(max = 100, message = "100 caractères maximum") String nom) {
}