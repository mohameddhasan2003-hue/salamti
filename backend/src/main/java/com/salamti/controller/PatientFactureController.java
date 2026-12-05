package com.salamti.controller;

import com.salamti.dto.FactureResponse;
import com.salamti.service.FactureService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Le patient consulte ses factures (US30). */
@RestController
@RequestMapping("/api/patient/factures")
@RequiredArgsConstructor
public class PatientFactureController {

    private final FactureService service;

    @GetMapping
    public List<FactureResponse> factures(Authentication auth) {
        return service.mesFactures(auth.getName());
    }

    @GetMapping("/{id}")
    public FactureResponse facture(Authentication auth, @PathVariable Long id) {
        return service.maFacture(auth.getName(), id);
    }
}
