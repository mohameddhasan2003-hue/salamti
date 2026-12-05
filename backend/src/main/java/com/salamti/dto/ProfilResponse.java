package com.salamti.dto;

import java.time.LocalDate;

public record ProfilResponse(Long id, String nom, String prenom, String email, String telephone, String photo,
                             String role, LocalDate dateNaissance, String allergies) {
}