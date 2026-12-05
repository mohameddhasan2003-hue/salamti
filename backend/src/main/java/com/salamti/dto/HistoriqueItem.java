package com.salamti.dto;

import java.time.LocalDateTime;
import java.util.List;

/** Une consultation passée avec son diagnostic et la prescription associée. */
public record HistoriqueItem(Long consultationId, LocalDateTime date, String medecin, String specialite, String motif,
                             String diagnostic, List<LignePrescriptionDto> prescription) {
}
