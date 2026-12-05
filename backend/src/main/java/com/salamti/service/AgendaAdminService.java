package com.salamti.service;

import com.salamti.dto.AgendaResponse;
import com.salamti.dto.CreneauResponse;
import com.salamti.exception.ApiException;
import com.salamti.model.Medecin;
import com.salamti.repository.MedecinRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

/** BF9 : l'administrateur consulte l'agenda et les disponibilités d'un médecin. */
@Service
@RequiredArgsConstructor
public class AgendaAdminService {

    private final MedecinRepository medecins;
    private final CreneauService creneaux;

    @Transactional(readOnly = true)
    public AgendaResponse agenda(Long medecinId, LocalDate date) {
        Medecin m = medecins.findById(medecinId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Médecin introuvable"));
        LocalDate jour = date == null ? CreneauService.aujourdhui() : date;
        var liste = creneaux.calculer(m, jour, false).stream()
                .map(c -> new CreneauResponse(c.debut(), c.fin(), c.libre(),
                        c.occupant() == null ? null : CreneauService.nomComplet(c.occupant().getPatient()), null))
                .toList();
        return new AgendaResponse(m.getId(), CreneauService.nomComplet(m), m.getSpecialite().getNom(), jour,
                m.getDureeConsultation(), liste);
    }
}
