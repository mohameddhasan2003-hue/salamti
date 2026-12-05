package com.salamti.service;

import com.salamti.dto.TicketResponse;
import com.salamti.exception.ApiException;
import com.salamti.model.*;
import com.salamti.repository.TicketRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * Tickets et file d'attente (RG2, RG3). La file d'un médecin pour un jour contient les tickets
 * EN_ATTENTE et EN_COURS, classés par heure de rendez-vous. L'ordre est recalculé automatiquement.
 */
@Service
@RequiredArgsConstructor
public class FileAttenteService {

    private static final Set<StatutTicket> ACTIFS = EnumSet.of(StatutTicket.EN_ATTENTE, StatutTicket.EN_COURS);

    private final TicketRepository tickets;
    private final ComptesCourants courants;

    /** RG2 : un ticket est créé à la confirmation du rendez-vous. */
    @Transactional
    public Ticket creerTicket(RendezVous rv) {
        Long medecinId = rv.getMedecin().getId();
        long rang = tickets.compterDuJour(medecinId, rv.getDateRdv()) + 1;
        String nom = rv.getMedecin().getNom().trim();
        String prefixe = nom.isEmpty() ? "T" : nom.substring(0, 1).toUpperCase();
        Ticket t = new Ticket();
        t.setRendezVous(rv);
        t.setNumero(String.format("%s-%03d", prefixe, rang));
        t.setOrdreFile(0);
        t.setStatut(StatutTicket.EN_ATTENTE);
        tickets.save(t);
        recalculer(medecinId, rv.getDateRdv());
        return t;
    }

    /** RG3 : renumérote la file (1, 2, 3…) après chaque création, annulation ou changement d'état. */
    @Transactional
    public void recalculer(Long medecinId, LocalDate date) {
        int ordre = 1;
        for (Ticket t : tickets.duMedecin(medecinId, date, ACTIFS)) {
            t.setOrdreFile(ordre++);
        }
        tickets.flush();
    }

    /** BF23 : mes tickets actifs (aujourd'hui et jours à venir) avec position et attente estimée. */
    @Transactional(readOnly = true)
    public List<TicketResponse> mesTickets(String email) {
        Patient p = courants.patient(email);
        return tickets.duPatient(p.getId(), CreneauService.aujourdhui(), ACTIFS).stream()
                .map(this::versReponse).toList();
    }

    /** BF8 : file d'attente en lecture seule pour l'administrateur (statut : TOUT, EN_COURS ou EN_ATTENTE). */
    @Transactional(readOnly = true)
    public List<TicketResponse> fileAdmin(String statut, LocalDate date) {
        Set<StatutTicket> filtre;
        String s = statut == null ? "TOUT" : statut.trim().toUpperCase();
        switch (s) {
            case "TOUT" -> filtre = ACTIFS;
            case "EN_COURS" -> filtre = EnumSet.of(StatutTicket.EN_COURS);
            case "EN_ATTENTE" -> filtre = EnumSet.of(StatutTicket.EN_ATTENTE);
            default -> throw new ApiException(HttpStatus.BAD_REQUEST, "Filtre inconnu (TOUT, EN_COURS ou EN_ATTENTE)");
        }
        LocalDate jour = date == null ? CreneauService.aujourdhui() : date;
        return tickets.duJour(jour, filtre).stream()
                .sorted(Comparator.comparing((Ticket t) -> t.getRendezVous().getMedecin().getNom(), String.CASE_INSENSITIVE_ORDER)
                        .thenComparingInt(Ticket::getOrdreFile))
                .map(this::versReponse).toList();
    }

    public TicketResponse versReponse(Ticket t) {
        RendezVous rv = t.getRendezVous();
        Medecin m = rv.getMedecin();
        boolean actif = ACTIFS.contains(t.getStatut());
        int devant = actif ? Math.max(0, t.getOrdreFile() - 1) : 0;
        int attente = t.getStatut() == StatutTicket.EN_COURS ? 0 : devant * m.getDureeConsultation();
        return new TicketResponse(t.getId(), t.getNumero(), rv.getId(), m.getId(), CreneauService.nomComplet(m),
                CreneauService.nomComplet(rv.getPatient()), rv.getDateRdv(), rv.getHeureDebut(),
                t.getStatut().name(), actif ? t.getOrdreFile() : 0, devant, attente);
    }
}
