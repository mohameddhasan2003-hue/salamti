package com.salamti.service;

import com.salamti.dto.TableauDeBordResponse;
import com.salamti.model.*;
import com.salamti.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.EnumSet;
import java.util.List;

/** US22 : tableau de bord de l'administrateur (patients, médecins en service, rendez-vous, factures, file). */
@Service
@RequiredArgsConstructor
public class TableauDeBordService {

    private final UtilisateurRepository utilisateurs;
    private final MedecinRepository medecins;
    private final DisponibiliteRepository disponibilites;
    private final RendezVousRepository rendezVous;
    private final FactureRepository factures;
    private final TicketRepository tickets;

    @Transactional(readOnly = true)
    public TableauDeBordResponse aujourdhui() {
        LocalDate jour = CreneauService.aujourdhui();

        long confirmes = 0, termines = 0, annules = 0;
        for (Object[] ligne : rendezVous.compterParStatut(jour)) {
            long n = ((Number) ligne[1]).longValue();
            switch ((StatutRendezVous) ligne[0]) {
                case CONFIRME -> confirmes = n;
                case TERMINE -> termines = n;
                case ANNULE -> annules = n;
            }
        }

        long payees = 0, impayees = 0;
        BigDecimal encaisse = BigDecimal.ZERO, reste = BigDecimal.ZERO;
        List<Facture> duJour = factures.entre(jour.atStartOfDay(), jour.plusDays(1).atStartOfDay());
        for (Facture f : duJour) {
            if (f.getStatut() == StatutFacture.PAYEE) {
                payees++;
                encaisse = encaisse.add(f.getTotal());
            } else {
                impayees++;
                reste = reste.add(f.getTotal());
            }
        }

        long attente = tickets.duJour(jour, EnumSet.of(StatutTicket.EN_ATTENTE)).size();
        long enCours = tickets.duJour(jour, EnumSet.of(StatutTicket.EN_COURS)).size();

        return new TableauDeBordResponse(jour, utilisateurs.compterPatientsActifs(), medecins.countByActifTrue(),
                disponibilites.compterMedecinsEnService(jour),
                confirmes + termines + annules, confirmes, termines, annules,
                duJour.size(), payees, impayees, encaisse.setScale(3), reste.setScale(3), attente, enCours);
    }
}
