package com.salamti.dto;

import java.time.LocalDateTime;
import java.util.List;

public record PrescriptionResponse(Long id, Long consultationId, LocalDateTime date, String medecin, String specialite,
                                   String patient, String diagnostic, String allergies,
                                   List<LignePrescriptionDto> lignes) {
}
