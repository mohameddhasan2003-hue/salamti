package com.salamti.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/** Facture d'une consultation (montants en DT, 3 décimales). */
public record FactureResponse(Long id, String numero, Long consultationId, LocalDateTime dateEmission,
                              BigDecimal total, String statut, LocalDateTime datePaiement, String paiementPar,
                              String patient, String medecin, String specialite, String diagnostic,
                              List<LigneFactureDto> lignes) {
}
