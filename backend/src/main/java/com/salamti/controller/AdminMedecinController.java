package com.salamti.controller;

import com.salamti.dto.MedecinRequest;
import com.salamti.dto.MedecinResponse;
import com.salamti.service.MedecinsAdminService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/medecins")
@RequiredArgsConstructor
public class AdminMedecinController {

    private final MedecinsAdminService medecins;

    @GetMapping
    public List<MedecinResponse> lister(@RequestParam(required = false) String q,
                                        @RequestParam(required = false) Long specialiteId) {
        return medecins.lister(q, specialiteId);
    }

    @GetMapping("/{id}")
    public MedecinResponse obtenir(@PathVariable Long id) {
        return medecins.obtenir(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public MedecinResponse creer(@Valid @RequestBody MedecinRequest requete) {
        return medecins.creer(requete);
    }

    @PutMapping("/{id}")
    public MedecinResponse modifier(@PathVariable Long id, @Valid @RequestBody MedecinRequest requete) {
        return medecins.modifier(id, requete);
    }

    @DeleteMapping("/{id}")
    public Map<String, String> supprimer(@PathVariable Long id) {
        return Map.of("message", medecins.supprimer(id));
    }
}