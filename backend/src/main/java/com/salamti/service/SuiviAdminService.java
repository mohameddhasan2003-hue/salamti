package com.salamti.service;

import com.salamti.dto.MedecinServiceResponse;
import com.salamti.dto.RendezVousResponse;
import com.salamti.exception.ApiException;
import com.salamti.model.*;
import com.salamti.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;

/** US22 : détail des chiffres du tableau de bord (rendez-vous du jour, médecins en service). */
@Service
@RequiredArgsConstructor
public class SuiviAdminService {

    private static final DateTimeFormatter HEURE = DateTimeFormatter.ofPattern("HH:mm");

    private final RendezVousRepository rendezVous;
    private final TicketRepository tickets;
    private final MedecinRepository medecins;
    private final DisponibiliteRepository disponibilites;

    /** Tous les rendez-vous d'un jour (aujourd'hui par défaut), filtre TOUT / CONFIRME / TERMINE / ANNULE. */
    @Transactional(readOnly = true)
    public List<RendezVousResponse> rendezVousDuJour(LocalDate date, String statut) {
        String s = statut == null || statut.isBlank() ? "TOUT" : statut.trim().toUpperCase(Locale.ROOT);
        StatutRendezVous filtre;
        switch (s) {
            case "TOUT" -> filtre = null;
            case "CONFIRME" -> filtre = StatutRendezVous.CONFIRME;
            case "TERMINE" -> filtre = StatutRendezVous.TERMINE;
            case "ANNULE" -> filtre = StatutRendezVous.ANNULE;
            default -> throw new ApiException(HttpStatus.BAD_REQUEST,
                    "Filtre inconnu (TOUT, CONFIRME, TERMINE ou ANNULE)");
        }
        LocalDate jour = date == null ? CreneauService.aujourdhui() : date;
        return rendezVous.findByDateRdvOrderByHeureDebutAsc(jour).stream()
                .filter(r -> filtre == null || r.getStatut() == filtre)
                .sorted(Comparator.comparing(RendezVous::getHeureDebut)
                        .thenComparing(r -> r.getMedecin().getNom(), String.CASE_INSENSITIVE_ORDER))
                .map(this::versReponse).toList();
    }

    /** Médecins actifs qui ont des horaires aujourd'hui, ceux en consultation en premier. */
    @Transactional(readOnly = true)
    public List<MedecinServiceResponse> medecinsEnService() {
        LocalDate jour = CreneauService.aujourdhui();
        List<MedecinServiceResponse> resultat = new ArrayList<>();
        for (Medecin m : medecins.findByActifTrue()) {
            List<Disponibilite> horaires =
                    disponibilites.findByMedecinIdAndDateDispoAndActifTrueOrderByHeureDebutAsc(m.getId(), jour);
            if (horaires.isEmpty()) {
                continue;
            }
            List<RendezVous> rdvs = rendezVous.findByMedecinIdAndDateRdvAndStatutNot(m.getId(), jour,
                    StatutRendezVous.ANNULE);
            Ticket enCours = tickets.duMedecin(m.getId(), jour, EnumSet.of(StatutTicket.EN_COURS)).stream()
                    .findFirst().orElse(null);
            int attente = tickets.duMedecin(m.getId(), jour, EnumSet.of(StatutTicket.EN_ATTENTE)).size();
            int termines = (int) rdvs.stream().filter(r -> r.getStatut() == StatutRendezVous.TERMINE).count();
            resultat.add(new MedecinServiceResponse(m.getId(), CreneauService.nomComplet(m),
                    m.getSpecialite().getNom(), m.getService().getNom(),
                    horaires.stream().map(d -> d.getHeureDebut().format(HEURE) + " - " + d.getHeureFin().format(HEURE))
                            .toList(),
                    enCours != null ? "EN_CONSULTATION" : "DISPONIBLE",
                    enCours == null ? null : CreneauService.nomComplet(enCours.getRendezVous().getPatient()),
                    attente, termines, rdvs.size()));
        }
        resultat.sort(Comparator.comparing((MedecinServiceResponse r) -> !"EN_CONSULTATION".equals(r.statut()))
                .thenComparing(MedecinServiceResponse::nom, String.CASE_INSENSITIVE_ORDER));
        return resultat;
    }

    private RendezVousResponse versReponse(RendezVous rv) {
        Medecin m = rv.getMedecin();
        Patient p = rv.getPatient();
        Ticket t = tickets.findByRendezVousId(rv.getId()).orElse(null);
        return new RendezVousResponse(rv.getId(), m.getId(), CreneauService.nomComplet(m), m.getSpecialite().getNom(),
                p.getId(), CreneauService.nomComplet(p), rv.getDateRdv(), rv.getHeureDebut(), rv.getHeureFin(),
                rv.getMotif(), rv.getStatut().name(), t == null ? null : t.getNumero(),
                t == null ? null : t.getStatut().name());
    }
}
