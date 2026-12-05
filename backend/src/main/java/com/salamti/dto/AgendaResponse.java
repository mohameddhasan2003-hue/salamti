package com.salamti.dto;

import java.time.LocalDate;
import java.util.List;

public record AgendaResponse(Long medecinId, String medecin, String specialite, LocalDate date,
                             int dureeConsultation, List<CreneauResponse> creneaux) {
}
