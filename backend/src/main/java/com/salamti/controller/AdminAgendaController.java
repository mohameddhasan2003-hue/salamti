package com.salamti.controller;

import com.salamti.dto.AgendaResponse;
import com.salamti.dto.TicketResponse;
import com.salamti.service.AgendaAdminService;
import com.salamti.service.FileAttenteService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

/** L'administrateur consulte l'agenda des médecins et la file d'attente (lecture seule). */
@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminAgendaController {

    private final AgendaAdminService agenda;
    private final FileAttenteService file;

    @GetMapping("/agenda/{medecinId}")
    public AgendaResponse agenda(@PathVariable Long medecinId,
                                 @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return agenda.agenda(medecinId, date);
    }

    @GetMapping("/file-attente")
    public List<TicketResponse> fileAttente(@RequestParam(required = false) String statut,
                                            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return file.fileAdmin(statut, date);
    }
}
