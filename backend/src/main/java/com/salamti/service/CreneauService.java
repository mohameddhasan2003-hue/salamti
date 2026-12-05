package com.salamti.service;

import com.salamti.model.*;
import com.salamti.repository.DisponibiliteRepository;
import com.salamti.repository.RendezVousRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

/**
 * Donne les créneaux d'un médecin pour une date : ce sont exactement ceux qu'il a saisis lui-même.
 * Un créneau est occupé dès qu'un rendez-vous non annulé le chevauche (RG5).
 */
@Component
@RequiredArgsConstructor
public class CreneauService {

    public static final ZoneId FUSEAU = ZoneId.of("Africa/Tunis");

    private final DisponibiliteRepository disponibilites;
    private final RendezVousRepository rendezVous;

    public record Creneau(Long id, LocalTime debut, LocalTime fin, RendezVous occupant) {
        public boolean libre() {
            return occupant == null;
        }
    }

    public static LocalDate aujourdhui() {
        return LocalDate.now(FUSEAU);
    }

    public static LocalDateTime maintenant() {
        return LocalDateTime.now(FUSEAU);
    }

    /** @param seulementFuturs si vrai, les créneaux déjà passés (aujourd'hui) ne sont pas proposés */
    public List<Creneau> calculer(Medecin m, LocalDate date, boolean seulementFuturs) {
        List<Creneau> resultat = new ArrayList<>();
        LocalDateTime maintenant = maintenant();
        if (seulementFuturs && date.isBefore(maintenant.toLocalDate())) {
            return resultat;
        }
        List<RendezVous> pris = rendezVous.findByMedecinIdAndDateRdvAndStatutNot(m.getId(), date, StatutRendezVous.ANNULE);
        for (Disponibilite d : disponibilites.findByMedecinIdAndDateDispoAndActifTrueOrderByHeureDebutAsc(m.getId(), date)) {
            LocalTime debut = d.getHeureDebut();
            LocalTime fin = d.getHeureFin();
            if (seulementFuturs && !LocalDateTime.of(date, debut).isAfter(maintenant)) {
                continue;
            }
            RendezVous occupant = pris.stream()
                    .filter(r -> r.getHeureDebut().isBefore(fin) && r.getHeureFin().isAfter(debut))
                    .findFirst().orElse(null);
            resultat.add(new Creneau(d.getId(), debut, fin, occupant));
        }
        return resultat;
    }

    public static String nomComplet(Utilisateur u) {
        return u.getPrenom() + " " + u.getNom();
    }
}
