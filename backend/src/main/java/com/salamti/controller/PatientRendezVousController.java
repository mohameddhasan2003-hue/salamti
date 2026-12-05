package com.salamti.controller;

import com.salamti.dto.*;
import com.salamti.service.FileAttenteService;
import com.salamti.service.RendezVousService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

/** Espace du patient : trouver un médecin, réserver, annuler, consulter ses rendez-vous et sa file. */
@RestController
@RequestMapping("/api/patient")
@RequiredArgsConstructor
public class PatientRendezVousController {

    private final RendezVousService rendezVous;
    private final FileAttenteService file;

    @GetMapping("/specialites")
    public List<ReferentielResponse> specialites() {
        return rendezVous.listerSpecialites();
    }

    @GetMapping("/medecins-disponibles")
    public List<MedecinDisponibleResponse> medecinsDisponibles(
            @RequestParam(required = false) Long specialiteId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return rendezVous.medecinsDisponibles(specialiteId, date);
    }

    @GetMapping("/medecins/{id}/creneaux")
    public List<CreneauResponse> creneaux(@PathVariable Long id,
                                          @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return rendezVous.creneauxLibres(id, date);
    }

    @PostMapping("/rendez-vous")
    @ResponseStatus(HttpStatus.CREATED)
    public RendezVousResponse reserver(Authentication auth, @Valid @RequestBody RendezVousRequest requete) {
        return rendezVous.reserver(auth.getName(), requete);
    }

    @PutMapping("/rendez-vous/{id}/annuler")
    public RendezVousResponse annuler(Authentication auth, @PathVariable Long id) {
        return rendezVous.annuler(auth.getName(), id);
    }

    @GetMapping("/rendez-vous")
    public MesRendezVousResponse mesRendezVous(Authentication auth) {
        return rendezVous.mesRendezVous(auth.getName());
    }

    @GetMapping("/file-attente")
    public List<TicketResponse> fileAttente(Authentication auth) {
        return file.mesTickets(auth.getName());
    }
}
