package com.salamti.controller;

import com.salamti.dto.TableauDeBordResponse;
import com.salamti.service.TableauDeBordService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Tableau de bord de l'administrateur (US22). */
@RestController
@RequestMapping("/api/admin/tableau-de-bord")
@RequiredArgsConstructor
public class AdminTableauDeBordController {

    private final TableauDeBordService service;

    @GetMapping
    public TableauDeBordResponse tableauDeBord() {
        return service.aujourdhui();
    }
}
