package com.salamti.dto;

public record AuthResponse(String token, String role, Long id, String nom, String prenom, String email) {
}
