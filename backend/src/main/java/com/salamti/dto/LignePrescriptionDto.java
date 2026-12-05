package com.salamti.dto;

import jakarta.validation.constraints.NotBlank;

public record LignePrescriptionDto(
        @NotBlank(message = "Le médicament est obligatoire") String medicament,
        @NotBlank(message = "La posologie est obligatoire") String posologie,
        @NotBlank(message = "La durée est obligatoire") String duree) {
}
