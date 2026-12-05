package com.salamti.service;

import com.salamti.dto.FactureResponse;
import com.salamti.dto.LigneFactureDto;
import com.salamti.exception.ApiException;
import com.salamti.model.*;
import com.salamti.repository.FactureRepository;
import com.salamti.repository.UtilisateurRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;

/** US30, US31, US23, US24 : facture automatique, factures du patient, factures du jour et paiement (admin). */
@Service
@RequiredArgsConstructor
public class FactureService {

    private final FactureRepository factures;
    private final ComptesCourants courants;
    private final UtilisateurRepository utilisateurs;

    /** Prix unique d'une consultation, en DT (modifiable avec salamti.facture.prix-consultation). */
    @Value("${salamti.facture.prix-consultation:40.000}")
    private BigDecimal prixConsultation;

    // ------------------------------------------------------------------ création automatique

    /** US31 / RG4 : une seule facture par consultation, créée quand le médecin termine la consultation. */
    @Transactional
    public Facture creerPourConsultation(Consultation c) {
        return factures.findByConsultationId(c.getId()).orElseGet(() -> {
            BigDecimal prix = prixConsultation.setScale(3, java.math.RoundingMode.HALF_UP);
            Facture f = new Facture();
            f.setConsultation(c);
            f.setNumero("TMP" + (System.nanoTime() % 1_000_000_000_000L));
            f.setDateEmission(CreneauService.maintenant());
            f.setTotal(prix);
            f.setStatut(StatutFacture.NON_PAYEE);
            LigneFacture l = new LigneFacture();
            l.setFacture(f);
            l.setLibelle("Consultation - " + c.getRendezVous().getMedecin().getSpecialite().getNom());
            l.setMontant(prix);
            f.getLignes().add(l);
            factures.save(f);
            f.setNumero(String.format("F-%04d", f.getId()));
            return factures.save(f);
        });
    }

    // ------------------------------------------------------------------ patient

    @Transactional(readOnly = true)
    public List<FactureResponse> mesFactures(String email) {
        Patient p = courants.patient(email);
        return factures.duPatient(p.getId()).stream().map(this::versReponse).toList();
    }

    @Transactional(readOnly = true)
    public FactureResponse maFacture(String email, Long id) {
        Patient p = courants.patient(email);
        return factures.findById(id)
                .filter(f -> f.getConsultation().getRendezVous().getPatient().getId().equals(p.getId()))
                .map(this::versReponse)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Facture introuvable"));
    }

    // ------------------------------------------------------------------ administrateur

    /** US23 : factures d'un jour (aujourd'hui par défaut), filtre TOUT / PAYEE / NON_PAYEE et recherche. */
    @Transactional(readOnly = true)
    public List<FactureResponse> facturesDuJour(String statut, LocalDate date, String recherche) {
        String s = statut == null || statut.isBlank() ? "TOUT" : statut.trim().toUpperCase(Locale.ROOT);
        StatutFacture filtre;
        switch (s) {
            case "TOUT" -> filtre = null;
            case "PAYEE" -> filtre = StatutFacture.PAYEE;
            case "NON_PAYEE" -> filtre = StatutFacture.NON_PAYEE;
            default -> throw new ApiException(HttpStatus.BAD_REQUEST, "Filtre inconnu (TOUT, PAYEE ou NON_PAYEE)");
        }
        LocalDate jour = date == null ? CreneauService.aujourdhui() : date;
        String q = recherche == null ? "" : recherche.trim().toLowerCase(Locale.ROOT);
        return factures.entre(jour.atStartOfDay(), jour.plusDays(1).atStartOfDay()).stream()
                .filter(f -> filtre == null || f.getStatut() == filtre)
                .map(this::versReponse)
                .filter(r -> q.isEmpty() || r.numero().toLowerCase(Locale.ROOT).contains(q)
                        || r.patient().toLowerCase(Locale.ROOT).contains(q)
                        || r.medecin().toLowerCase(Locale.ROOT).contains(q))
                .toList();
    }

    /** US24 : enregistre le paiement (date du jour et administrateur qui l'a saisi). */
    @Transactional
    public FactureResponse enregistrerPaiement(String emailAdmin, Long id) {
        Administrateur admin = utilisateurs.findByEmail(emailAdmin)
                .filter(u -> u instanceof Administrateur).map(u -> (Administrateur) u)
                .orElseThrow(() -> new ApiException(HttpStatus.FORBIDDEN, "Accès réservé aux administrateurs"));
        Facture f = factures.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Facture introuvable"));
        if (f.getStatut() == StatutFacture.PAYEE) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Cette facture est déjà payée");
        }
        f.setStatut(StatutFacture.PAYEE);
        f.setDatePaiement(LocalDateTime.now(CreneauService.FUSEAU));
        f.setPaiementPar(admin);
        return versReponse(factures.save(f));
    }

    // ------------------------------------------------------------------ outils

    private FactureResponse versReponse(Facture f) {
        Consultation c = f.getConsultation();
        RendezVous rv = c.getRendezVous();
        List<LigneFactureDto> lignes = f.getLignes().stream()
                .map(l -> new LigneFactureDto(l.getLibelle(), l.getMontant())).toList();
        return new FactureResponse(f.getId(), f.getNumero(), c.getId(), f.getDateEmission(), f.getTotal(),
                f.getStatut().name(), f.getDatePaiement(),
                f.getPaiementPar() == null ? null : CreneauService.nomComplet(f.getPaiementPar()),
                CreneauService.nomComplet(rv.getPatient()), CreneauService.nomComplet(rv.getMedecin()),
                rv.getMedecin().getSpecialite().getNom(), c.getDiagnostic(), lignes);
    }
}
