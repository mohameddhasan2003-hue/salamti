package com.salamti.controller;

import com.salamti.dto.NomRequest;
import com.salamti.dto.ReferentielResponse;
import com.salamti.service.ReferentielAdminService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminReferentielController {

    private final ReferentielAdminService referentiel;

    // ----- Services
    @GetMapping("/services")
    public List<ReferentielResponse> services() {
        return referentiel.listerServices();
    }

    @PostMapping("/services")
    @ResponseStatus(HttpStatus.CREATED)
    public ReferentielResponse creerService(@Valid @RequestBody NomRequest requete) {
        return referentiel.creerService(requete.nom());
    }

    @PutMapping("/services/{id}")
    public ReferentielResponse modifierService(@PathVariable Long id, @Valid @RequestBody NomRequest requete) {
        return referentiel.modifierService(id, requete.nom());
    }

    @DeleteMapping("/services/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void supprimerService(@PathVariable Long id) {
        referentiel.supprimerService(id);
    }

    // ----- Spécialités
    @GetMapping("/specialites")
    public List<ReferentielResponse> specialites() {
        return referentiel.listerSpecialites();
    }

    @PostMapping("/specialites")
    @ResponseStatus(HttpStatus.CREATED)
    public ReferentielResponse creerSpecialite(@Valid @RequestBody NomRequest requete) {
        return referentiel.creerSpecialite(requete.nom());
    }

    @PutMapping("/specialites/{id}")
    public ReferentielResponse modifierSpecialite(@PathVariable Long id, @Valid @RequestBody NomRequest requete) {
        return referentiel.modifierSpecialite(id, requete.nom());
    }

    @DeleteMapping("/specialites/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void supprimerSpecialite(@PathVariable Long id) {
        referentiel.supprimerSpecialite(id);
    }
}