package com.salamti.service;

import com.salamti.dto.*;
import com.salamti.exception.ApiException;
import com.salamti.model.*;
import com.salamti.repository.ConsultationRepository;
import com.salamti.repository.MedecinRepository;
import com.salamti.repository.RendezVousRepository;
import com.salamti.repository.SpecialiteRepository;
import com.salamti.repository.TicketRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

/** BF19 à BF21 (patient) et BF11 (planning du médecin). */
@Service
@RequiredArgsConstructor
public class RendezVousService {

    private static final int JOURS_MAX = 60;

    private final ComptesCourants courants;
    private final MedecinRepository medecins;
    private final SpecialiteRepository specialites;
    private final RendezVousRepository rendezVous;
    private final TicketRepository tickets;
    private final CreneauService creneaux;
    private final FileAttenteService file;
    private final ConsultationRepository consultations;
    private final FactureService factures;

    // ------------------------------------------------------------------ patient

    @Transactional(readOnly = true)
    public List<ReferentielResponse> listerSpecialites() {
        return specialites.findAll().stream()
                .sorted(Comparator.comparing(Specialite::getNom, String.CASE_INSENSITIVE_ORDER))
                .map(s -> new ReferentielResponse(s.getId(), s.getNom(), medecins.countBySpecialiteId(s.getId())))
                .toList();
    }

    /** Seuls les médecins qui ont au moins un créneau libre ce jour-là sont proposés. */
    @Transactional(readOnly = true)
    public List<MedecinDisponibleResponse> medecinsDisponibles(Long specialiteId, LocalDate date) {
        LocalDate jour = verifierDate(date);
        List<MedecinDisponibleResponse> liste = new ArrayList<>();
        for (Medecin m : medecins.findByActifTrue()) {
            if (specialiteId != null && !m.getSpecialite().getId().equals(specialiteId)) {
                continue;
            }
            int libres = (int) creneaux.calculer(m, jour, true).stream().filter(CreneauService.Creneau::libre).count();
            if (libres > 0) {
                liste.add(new MedecinDisponibleResponse(m.getId(), m.getNom(), m.getPrenom(),
                        m.getSpecialite().getId(), m.getSpecialite().getNom(), m.getService().getNom(),
                        m.getDureeConsultation(), libres));
            }
        }
        liste.sort(Comparator.comparing(MedecinDisponibleResponse::nom, String.CASE_INSENSITIVE_ORDER));
        return liste;
    }

    /** Créneaux libres d'un médecin : un créneau déjà réservé n'est plus proposé (RG5). */
    @Transactional(readOnly = true)
    public List<CreneauResponse> creneauxLibres(Long medecinId, LocalDate date) {
        LocalDate jour = verifierDate(date);
        Medecin m = medecinActif(medecinId);
        return creneaux.calculer(m, jour, true).stream()
                .filter(CreneauService.Creneau::libre)
                .map(c -> new CreneauResponse(c.debut(), c.fin(), true, null, null))
                .toList();
    }

    /** RG1 : confirmation automatique si le créneau est libre ; RG2 : le ticket est créé en même temps. */
    @Transactional
    public RendezVousResponse reserver(String email, RendezVousRequest r) {
        Patient p = courants.patient(email);
        Medecin m = medecinActif(r.medecinId());
        verifierDate(r.date());
        CreneauService.Creneau c = creneaux.calculer(m, r.date(), true).stream()
                .filter(x -> x.debut().equals(r.heureDebut()))
                .findFirst()
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "Ce créneau n'existe pas ou n'est plus proposé"));
        if (!c.libre()) {
            throw new ApiException(HttpStatus.CONFLICT, "Ce créneau est déjà réservé");
        }
        if (rendezVous.patientOccupe(p.getId(), r.date(), c.debut(), c.fin())) {
            throw new ApiException(HttpStatus.CONFLICT, "Vous avez déjà un rendez-vous à cette heure");
        }
        RendezVous rv = new RendezVous();
        rv.setPatient(p);
        rv.setMedecin(m);
        rv.setDateRdv(r.date());
        rv.setHeureDebut(c.debut());
        rv.setHeureFin(c.fin());
        rv.setMotif(r.motif() == null || r.motif().isBlank() ? null : r.motif().trim());
        rv.setStatut(StatutRendezVous.CONFIRME);
        try {
            rendezVous.saveAndFlush(rv);
        } catch (DataIntegrityViolationException e) {
            throw new ApiException(HttpStatus.CONFLICT, "Ce créneau vient d'être réservé par un autre patient");
        }
        Ticket t = file.creerTicket(rv);
        return versReponse(rv, t);
    }

    /** BF20 : le rendez-vous passe à Annulé et le créneau redevient réservable. */
    @Transactional
    public RendezVousResponse annuler(String email, Long id) {
        Patient p = courants.patient(email);
        RendezVous rv = rendezVous.findById(id)
                .filter(x -> x.getPatient().getId().equals(p.getId()))
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Rendez-vous introuvable"));
        if (rv.getStatut() != StatutRendezVous.CONFIRME) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Ce rendez-vous ne peut plus être annulé");
        }
        Ticket t = tickets.findByRendezVousId(rv.getId()).orElse(null);
        if (t != null && t.getStatut() == StatutTicket.EN_COURS) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "La consultation est déjà en cours");
        }
        if (!LocalDateTime.of(rv.getDateRdv(), rv.getHeureDebut()).isAfter(CreneauService.maintenant())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Un rendez-vous passé ne peut pas être annulé");
        }
        rv.setStatut(StatutRendezVous.ANNULE);
        if (t != null) {
            t.setStatut(StatutTicket.ANNULE);
        }
        rendezVous.flush();
        file.recalculer(rv.getMedecin().getId(), rv.getDateRdv());
        return versReponse(rv, t);
    }

    /** BF21 : deux listes, à venir puis passés (les rendez-vous annulés sont dans les passés). */
    @Transactional(readOnly = true)
    public MesRendezVousResponse mesRendezVous(String email) {
        Patient p = courants.patient(email);
        LocalDateTime maintenant = CreneauService.maintenant();
        List<RendezVousResponse> aVenir = new ArrayList<>();
        List<RendezVousResponse> passes = new ArrayList<>();
        for (RendezVous rv : rendezVous.findByPatientIdOrderByDateRdvAscHeureDebutAsc(p.getId())) {
            boolean futur = rv.getStatut() == StatutRendezVous.CONFIRME
                    && LocalDateTime.of(rv.getDateRdv(), rv.getHeureDebut()).isAfter(maintenant);
            (futur ? aVenir : passes).add(versReponse(rv));
        }
        Collections.reverse(passes);
        return new MesRendezVousResponse(aVenir, passes);
    }

    // ------------------------------------------------------------------ médecin

    /** BF11 : rendez-vous du jour avec patient, motif, heure et statut. */
    @Transactional(readOnly = true)
    public List<RendezVousResponse> planning(String email, LocalDate date) {
        Medecin m = courants.medecin(email);
        LocalDate jour = date == null ? CreneauService.aujourdhui() : date;
        return rendezVous.findByMedecinIdAndDateRdvOrderByHeureDebutAsc(m.getId(), jour).stream()
                .map(this::versReponse).toList();
    }

    /** Le médecin appelle le patient : son ticket passe à EN_COURS (un seul à la fois). */
    @Transactional
    public RendezVousResponse demarrer(String email, Long id) {
        Medecin m = courants.medecin(email);
        RendezVous rv = rendezVousDuMedecin(m, id);
        if (rv.getStatut() != StatutRendezVous.CONFIRME) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Ce rendez-vous n'est pas confirmé");
        }
        if (!rv.getDateRdv().equals(CreneauService.aujourdhui())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Seuls les rendez-vous du jour peuvent être démarrés");
        }
        Ticket t = ticketDe(rv);
        if (t.getStatut() != StatutTicket.EN_ATTENTE) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Ce patient n'est pas en attente");
        }
        if (!tickets.duMedecin(m.getId(), rv.getDateRdv(), EnumSet.of(StatutTicket.EN_COURS)).isEmpty()) {
            throw new ApiException(HttpStatus.CONFLICT, "Terminez d'abord la consultation en cours");
        }
        t.setStatut(StatutTicket.EN_COURS);
        file.recalculer(m.getId(), rv.getDateRdv());
        return versReponse(rv, t);
    }

    /** Fin de la consultation (consultation saisie obligatoire) : TERMINE, la file avance, la facture est créée. */
    @Transactional
    public RendezVousResponse terminer(String email, Long id) {
        Medecin m = courants.medecin(email);
        RendezVous rv = rendezVousDuMedecin(m, id);
        Ticket t = ticketDe(rv);
        if (t.getStatut() != StatutTicket.EN_COURS) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Cette consultation n'est pas en cours");
        }
        Consultation consultation = consultations.findByRendezVousId(rv.getId()).orElseThrow(() ->
                new ApiException(HttpStatus.BAD_REQUEST,
                        "Enregistrez la consultation (diagnostic obligatoire) avant de la terminer"));
        t.setStatut(StatutTicket.TERMINE);
        rv.setStatut(StatutRendezVous.TERMINE);
        rendezVous.flush();
        factures.creerPourConsultation(consultation);
        file.recalculer(m.getId(), rv.getDateRdv());
        return versReponse(rv, t);
    }

    // ------------------------------------------------------------------ outils

    private LocalDate verifierDate(LocalDate date) {
        LocalDate aujourdhui = CreneauService.aujourdhui();
        LocalDate jour = date == null ? aujourdhui : date;
        if (jour.isBefore(aujourdhui)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "La date est déjà passée");
        }
        if (jour.isAfter(aujourdhui.plusDays(JOURS_MAX))) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "Les rendez-vous sont ouverts sur " + JOURS_MAX + " jours au maximum");
        }
        return jour;
    }

    private Medecin medecinActif(Long id) {
        return medecins.findById(id)
                .filter(Medecin::isActif)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Médecin introuvable"));
    }

    private RendezVous rendezVousDuMedecin(Medecin m, Long id) {
        return rendezVous.findById(id)
                .filter(x -> x.getMedecin().getId().equals(m.getId()))
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Rendez-vous introuvable"));
    }

    private Ticket ticketDe(RendezVous rv) {
        return tickets.findByRendezVousId(rv.getId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Ticket introuvable"));
    }

    private RendezVousResponse versReponse(RendezVous rv) {
        return versReponse(rv, tickets.findByRendezVousId(rv.getId()).orElse(null));
    }

    private RendezVousResponse versReponse(RendezVous rv, Ticket t) {
        Medecin m = rv.getMedecin();
        Patient p = rv.getPatient();
        return new RendezVousResponse(rv.getId(), m.getId(), CreneauService.nomComplet(m), m.getSpecialite().getNom(),
                p.getId(), CreneauService.nomComplet(p), rv.getDateRdv(), rv.getHeureDebut(), rv.getHeureFin(),
                rv.getMotif(), rv.getStatut().name(), t == null ? null : t.getNumero(),
                t == null ? null : t.getStatut().name());
    }
}
