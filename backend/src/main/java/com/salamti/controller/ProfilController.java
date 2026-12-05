package com.salamti.controller;

import com.salamti.dto.MotDePasseRequest;
import com.salamti.dto.ProfilResponse;
import com.salamti.dto.ProfilUpdateRequest;
import com.salamti.service.ProfilService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/** Profil de l'utilisateur connecté (les trois rôles). */
@RestController
@RequestMapping("/api/profil")
@RequiredArgsConstructor
public class ProfilController {

    private final ProfilService profilService;

    @GetMapping
    public ProfilResponse moi(Authentication auth) {
        return profilService.moi(auth.getName());
    }

    @PutMapping
    public ProfilResponse modifier(Authentication auth, @Valid @RequestBody ProfilUpdateRequest requete) {
        return profilService.modifier(auth.getName(), requete);
    }

    @PutMapping("/mot-de-passe")
    public Map<String, String> changerMotDePasse(Authentication auth, @Valid @RequestBody MotDePasseRequest requete) {
        profilService.changerMotDePasse(auth.getName(), requete);
        return Map.of("message", "Mot de passe modifié.");
    }
}