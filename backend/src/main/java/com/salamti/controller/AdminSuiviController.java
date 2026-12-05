package com.salamti.controller;

import com.salamti.dto.MedecinServiceResponse;
import com.salamti.dto.RendezVousResponse;
import com.salamti.service.SuiviAdminService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

/** Détail des chiffres du tableau de bord : rendez-vous du jour et médecins en service (lecture seule). */
@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminSuiviController {

    private final SuiviAdminService service;

    @GetMapping("/rendez-vous")
    public List<RendezVousResponse> rendezVous(@RequestParam(required = false) String statut,
                                               @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return service.rendezVousDuJour(date, statut);
    }

    @GetMapping("/medecins-en-service")
    public List<MedecinServiceResponse> medecinsEnService() {
        return service.medecinsEnService();
    }
}
