package com.salamti.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;

import java.util.List;

public record PrescriptionRequest(
        @NotEmpty(message = "Ajoutez au moins un médicament") @Valid List<LignePrescriptionDto> lignes) {
}
