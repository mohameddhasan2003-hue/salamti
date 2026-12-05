package com.salamti.dto;

public record MedecinResponse(Long id, String nom, String prenom, String email, String telephone,
                              Long specialiteId, String specialite, Long serviceId, String service,
                              int dureeConsultation, boolean actif) {
}