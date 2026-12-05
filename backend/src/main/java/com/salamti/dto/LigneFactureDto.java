package com.salamti.dto;

import java.math.BigDecimal;

public record LigneFactureDto(String libelle, BigDecimal montant) {
}
