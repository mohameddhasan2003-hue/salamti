package com.salamti.dto;

public record MedecinDisponibleResponse(Long id, String nom, String prenom, Long specialiteId, String specialite,
                                        String service, int dureeConsultation, int creneauxLibres) {
}
