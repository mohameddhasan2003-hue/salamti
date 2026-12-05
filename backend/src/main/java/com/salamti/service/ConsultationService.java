package com.salamti.service;

import com.salamti.dto.*;
import com.salamti.exception.ApiException;
import com.salamti.model.*;
import com.salamti.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/** US25 à US29 et US32 : dossier médical, consultation, prescription. */
@Service
@RequiredArgsConstructor
public class ConsultationService {

    private final ComptesCourants courants;
    private final RendezVousRepository rendezVous;
    private final TicketRepository tickets;
    private final ConsultationRepository consultations;
    private final PrescriptionRepository prescriptions;
    private final UtilisateurRepository utilisateurs;

    // ------------------------------------------------------------------ dossier (médecin)

    /** Seul un médecin qui a (ou a eu) un rendez-vous non annulé avec ce patient peut ouvrir son dossier. */
    @Transactional(readOnly = true)
    public DossierResponse dossier(String email, Long patientId) {
        Medecin m = courants.medecin(email);
        Patient p = utilisateurs.findById(patientId)
                .filter(u -> u instanceof Patient).map(u -> (Patient) u)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Patient introuvable"));
        if (!rendezVous.existsByMedecinIdAndPatientIdAndStatutNot(m.getId(), p.getId(), StatutRendezVous.ANNULE)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Vous n'avez pas accès au dossier de ce patient");
        }
        String motif = rendezVous
                .findFirstByMedecinIdAndPatientIdAndStatutNotOrderByDateRdvDescHeureDebutDesc(
                        m.getId(), p.getId(), StatutRendezVous.ANNULE)
                .map(RendezVous::getMotif).orElse(null);
        List<HistoriqueItem> historique = consultations.duPatient(p.getId()).stream().map(this::versHistorique).toList();
        return new DossierResponse(p.getId(), p.getNom(), p.getPrenom(), p.getDateNaissance(), p.getTelephone(),
                p.getAllergies(), motif, historique.isEmpty() ? null : historique.get(0), historique);
    }

    // ------------------------------------------------------------------ consultation (médecin)

    /** Crée ou met à jour la consultation d'un rendez-vous démarré. */
    @Transactional
    public ConsultationResponse enregistrerConsultation(String email, Long rendezVousId, ConsultationRequest r) {
        Medecin m = courants.medecin(email);
        RendezVous rv = rendezVousDuMedecin(m, rendezVousId);
        Ticket t = tickets.findByRendezVousId(rv.getId()).orElse(null);
        boolean enCours = t != null && t.getStatut() == StatutTicket.EN_COURS;
        if (!enCours && rv.getStatut() != StatutRendezVous.TERMINE) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Démarrez la consultation avant de l'enregistrer");
        }
        Consultation c = consultations.findByRendezVousId(rv.getId()).orElseGet(() -> {
            Consultation nouvelle = new Consultation();
            nouvelle.setRendezVous(rv);
            nouvelle.setDateConsultation(LocalDateTime.now(CreneauService.FUSEAU));
            return nouvelle;
        });
        c.setMotif(vide(r.motif()) ? rv.getMotif() : r.motif().trim());
        c.setExamenClinique(r.examenClinique());
        c.setDiagnostic(r.diagnostic().trim());
        c.setNotes(r.notes());
        return versReponse(consultations.save(c));
    }

    @Transactional(readOnly = true)
    public ConsultationResponse consultation(String email, Long rendezVousId) {
        Medecin m = courants.medecin(email);
        RendezVous rv = rendezVousDuMedecin(m, rendezVousId);
        return consultations.findByRendezVousId(rv.getId()).map(this::versReponse)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Aucune consultation enregistrée"));
    }

    // ------------------------------------------------------------------ prescription (médecin)

    /** Rédige (ou remplace) la prescription : elle est aussitôt visible dans le compte du patient. */
    @Transactional
    public PrescriptionResponse prescrire(String email, Long rendezVousId, PrescriptionRequest r) {
        Medecin m = courants.medecin(email);
        RendezVous rv = rendezVousDuMedecin(m, rendezVousId);
        Consultation c = consultations.findByRendezVousId(rv.getId())
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "Enregistrez d'abord la consultation"));
        Prescription p = prescriptions.findByConsultationId(c.getId()).orElseGet(() -> {
            Prescription nouvelle = new Prescription();
            nouvelle.setConsultation(c);
            return nouvelle;
        });
        p.setDateEmission(LocalDateTime.now(CreneauService.FUSEAU));
        p.getLignes().clear();
        for (LignePrescriptionDto d : r.lignes()) {
            LignePrescription l = new LignePrescription();
            l.setPrescription(p);
            l.setMedicament(d.medicament().trim());
            l.setPosologie(d.posologie().trim());
            l.setDuree(d.duree().trim());
            p.getLignes().add(l);
        }
        return versPrescription(prescriptions.save(p));
    }

    @Transactional(readOnly = true)
    public PrescriptionResponse prescription(String email, Long rendezVousId) {
        Medecin m = courants.medecin(email);
        RendezVous rv = rendezVousDuMedecin(m, rendezVousId);
        Consultation c = consultations.findByRendezVousId(rv.getId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Aucune consultation enregistrée"));
        return prescriptions.findByConsultationId(c.getId()).map(this::versPrescription)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Aucune prescription pour cette consultation"));
    }

    // ------------------------------------------------------------------ patient

    @Transactional(readOnly = true)
    public List<PrescriptionResponse> prescriptionsDuPatient(String email) {
        Patient p = courants.patient(email);
        return prescriptions.duPatient(p.getId()).stream().map(this::versPrescription).toList();
    }

    // ------------------------------------------------------------------ outils

    private RendezVous rendezVousDuMedecin(Medecin m, Long id) {
        RendezVous rv = rendezVous.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Rendez-vous introuvable"));
        if (!rv.getMedecin().getId().equals(m.getId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Ce rendez-vous n'est pas le vôtre");
        }
        return rv;
    }

    private static boolean vide(String s) {
        return s == null || s.trim().isEmpty();
    }

    private ConsultationResponse versReponse(Consultation c) {
        RendezVous rv = c.getRendezVous();
        Patient p = rv.getPatient();
        return new ConsultationResponse(c.getId(), rv.getId(), p.getId(), CreneauService.nomComplet(p),
                CreneauService.nomComplet(rv.getMedecin()), c.getDateConsultation(), c.getMotif(),
                c.getExamenClinique(), c.getDiagnostic(), c.getNotes(), p.getAllergies());
    }

    private PrescriptionResponse versPrescription(Prescription p) {
        Consultation c = p.getConsultation();
        RendezVous rv = c.getRendezVous();
        return new PrescriptionResponse(p.getId(), c.getId(), p.getDateEmission(),
                CreneauService.nomComplet(rv.getMedecin()), rv.getMedecin().getSpecialite().getNom(),
                CreneauService.nomComplet(rv.getPatient()), c.getDiagnostic(), rv.getPatient().getAllergies(),
                lignes(p));
    }

    private List<LignePrescriptionDto> lignes(Prescription p) {
        return p.getLignes().stream()
                .map(l -> new LignePrescriptionDto(l.getMedicament(), l.getPosologie(), l.getDuree())).toList();
    }

    private HistoriqueItem versHistorique(Consultation c) {
        RendezVous rv = c.getRendezVous();
        List<LignePrescriptionDto> presc = prescriptions.findByConsultationId(c.getId())
                .map(this::lignes).orElse(List.of());
        return new HistoriqueItem(c.getId(), c.getDateConsultation(), CreneauService.nomComplet(rv.getMedecin()),
                rv.getMedecin().getSpecialite().getNom(), c.getMotif(), c.getDiagnostic(), presc);
    }
}
