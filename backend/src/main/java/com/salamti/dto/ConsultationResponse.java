package com.salamti.dto;

import java.time.LocalDateTime;

/** L'allergie du patient est rappelée dans la consultation (US32). */
public record ConsultationResponse(Long id, Long rendezVousId, Long patientId, String patient, String medecin,
                                   LocalDateTime date, String motif, String examenClinique, String diagnostic,
                                   String notes, String allergies) {
}
