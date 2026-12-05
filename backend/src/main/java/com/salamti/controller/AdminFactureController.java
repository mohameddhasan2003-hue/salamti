package com.salamti.controller;

import com.salamti.dto.FactureResponse;
import com.salamti.service.FactureService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

/** L'administrateur consulte les factures du jour et enregistre les paiements (US23, US24). */
@RestController
@RequestMapping("/api/admin/factures")
@RequiredArgsConstructor
public class AdminFactureController {

    private final FactureService service;

    @GetMapping
    public List<FactureResponse> factures(@RequestParam(required = false) String statut,
                                          @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                                          @RequestParam(required = false) String q) {
        return service.facturesDuJour(statut, date, q);
    }

    @PutMapping("/{id}/paiement")
    public FactureResponse payer(Authentication auth, @PathVariable Long id) {
        return service.enregistrerPaiement(auth.getName(), id);
    }
}
