package com.salamti.controller;

import com.salamti.dto.ActifRequest;
import com.salamti.dto.CompteModifRequest;
import com.salamti.dto.CompteRequest;
import com.salamti.dto.CompteResponse;
import com.salamti.model.Role;
import com.salamti.service.ComptesAdminService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/comptes")
@RequiredArgsConstructor
public class AdminCompteController {

    private final ComptesAdminService comptes;

    @GetMapping
    public List<CompteResponse> lister(@RequestParam(required = false) String q,
                                       @RequestParam(required = false) Role role) {
        return comptes.lister(q, role);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CompteResponse creer(@Valid @RequestBody CompteRequest requete) {
        return comptes.creer(requete);
    }

    @PatchMapping("/{id}/actif")
    public CompteResponse changerActif(@PathVariable Long id, @RequestBody ActifRequest requete, Authentication auth) {
        return comptes.changerActif(id, requete.actif(), auth.getName());
    }

    @PutMapping("/{id}")
    public CompteResponse modifier(@PathVariable Long id, @Valid @RequestBody CompteModifRequest requete,
                                   Authentication auth) {
        return comptes.modifier(id, requete, auth.getName());
    }

    @DeleteMapping("/{id}")
    public Map<String, String> supprimer(@PathVariable Long id, Authentication auth) {
        return Map.of("message", comptes.supprimer(id, auth.getName()));
    }
}
