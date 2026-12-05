package com.salamti.dto;

public record CompteResponse(Long id, String nom, String prenom, String email, String telephone, String role, boolean actif) {
}