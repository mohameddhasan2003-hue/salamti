package com.salamti.controller;

import com.salamti.dto.*;
import com.salamti.service.ConsultationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

/** Espace du médecin : dossier du patient, consultation et prescription. */
@RestController
@RequestMapping("/api/medecin")
@RequiredArgsConstructor
public class MedecinConsultationController {

    private final ConsultationService service;

    @GetMapping("/patients/{patientId}/dossier")
    public DossierResponse dossier(Authentication auth, @PathVariable Long patientId) {
        return service.dossier(auth.getName(), patientId);
    }

    @PutMapping("/rendez-vous/{id}/consultation")
    public ConsultationResponse enregistrer(Authentication auth, @PathVariable Long id,
                                            @Valid @RequestBody ConsultationRequest requete) {
        return service.enregistrerConsultation(auth.getName(), id, requete);
    }

    @GetMapping("/rendez-vous/{id}/consultation")
    public ConsultationResponse consultation(Authentication auth, @PathVariable Long id) {
        return service.consultation(auth.getName(), id);
    }

    @PutMapping("/rendez-vous/{id}/prescription")
    public PrescriptionResponse prescrire(Authentication auth, @PathVariable Long id,
                                          @Valid @RequestBody PrescriptionRequest requete) {
        return service.prescrire(auth.getName(), id, requete);
    }

    @GetMapping("/rendez-vous/{id}/prescription")
    public PrescriptionResponse prescription(Authentication auth, @PathVariable Long id) {
        return service.prescription(auth.getName(), id);
    }
}
