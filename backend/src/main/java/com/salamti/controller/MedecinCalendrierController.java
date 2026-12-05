package com.salamti.controller;

import com.salamti.dto.CreneauResponse;
import com.salamti.dto.CreneauSaisiRequest;
import com.salamti.dto.RendezVousResponse;
import com.salamti.service.CalendrierService;
import com.salamti.service.RendezVousService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

/** Espace du médecin : ses créneaux saisis, planning et déroulement des consultations. */
@RestController
@RequestMapping("/api/medecin")
@RequiredArgsConstructor
public class MedecinCalendrierController {

    private final CalendrierService calendrier;
    private final RendezVousService rendezVous;

    @GetMapping("/creneaux")
    public List<CreneauResponse> creneaux(Authentication auth,
                                          @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return calendrier.creneaux(auth.getName(), date);
    }

    /** Le médecin saisit un créneau (date + début + fin) ; la réponse donne les créneaux de ce jour. */
    @PostMapping("/creneaux")
    @ResponseStatus(HttpStatus.CREATED)
    public List<CreneauResponse> ajouterCreneau(Authentication auth, @Valid @RequestBody CreneauSaisiRequest requete) {
        return calendrier.ajouter(auth.getName(), requete);
    }

    /** Supprime un créneau libre ; la réponse donne les créneaux restants de ce jour. */
    @DeleteMapping("/creneaux/{id}")
    public List<CreneauResponse> supprimerCreneau(Authentication auth, @PathVariable Long id) {
        return calendrier.supprimer(auth.getName(), id);
    }

    @GetMapping("/rendez-vous")
    public List<RendezVousResponse> planning(Authentication auth,
                                             @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return rendezVous.planning(auth.getName(), date);
    }

    @PutMapping("/rendez-vous/{id}/demarrer")
    public RendezVousResponse demarrer(Authentication auth, @PathVariable Long id) {
        return rendezVous.demarrer(auth.getName(), id);
    }

    @PutMapping("/rendez-vous/{id}/terminer")
    public RendezVousResponse terminer(Authentication auth, @PathVariable Long id) {
        return rendezVous.terminer(auth.getName(), id);
    }
}
