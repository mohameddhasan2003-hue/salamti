package com.salamti.controller;

import com.salamti.dto.*;
import com.salamti.service.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest requete) {
        return authService.connecter(requete);
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public AuthResponse register(@Valid @RequestBody RegisterRequest requete) {
        return authService.inscrire(requete);
    }

    @PostMapping("/forgot-password")
    public Map<String, String> motDePasseOublie(@Valid @RequestBody ForgotPasswordRequest requete) {
        authService.demanderReinitialisation(requete.email());
        return Map.of("message", "Si un compte existe avec cet email, un lien de réinitialisation a été envoyé.");
    }

    @PostMapping("/reset-password")
    public Map<String, String> reinitialiser(@Valid @RequestBody ResetPasswordRequest requete) {
        authService.reinitialiser(requete);
        return Map.of("message", "Mot de passe modifié.");
    }
}
