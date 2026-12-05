package com.salamti.service;

import com.salamti.dto.MedecinRequest;
import com.salamti.dto.MedecinResponse;
import com.salamti.exception.ApiException;
import com.salamti.model.Medecin;
import com.salamti.model.Service;
import com.salamti.model.Specialite;
import com.salamti.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;

/** BF6 : ajouter, modifier et supprimer les médecins. */
@org.springframework.stereotype.Service
@RequiredArgsConstructor
public class MedecinsAdminService {

    private final MedecinRepository medecins;
    private final SpecialiteRepository specialites;
    private final ServiceRepository services;
    private final UtilisateurRepository utilisateurs;
    private final RendezVousRepository rendezVous;
    private final PasswordEncoder encodeur;

    @Transactional(readOnly = true)
    public List<MedecinResponse> lister(String recherche, Long specialiteId) {
        String motif = recherche == null ? "" : recherche.trim().toLowerCase();
        return medecins.findAll().stream()
                .filter(Medecin::isActif)   // un médecin « supprimé » mais conservé pour l'historique n'est plus listé
                .filter(m -> specialiteId == null || m.getSpecialite().getId().equals(specialiteId))
                .filter(m -> motif.isEmpty() || (m.getNom() + " " + m.getPrenom()).toLowerCase().contains(motif))
                .sorted(Comparator.comparing(Medecin::getNom, String.CASE_INSENSITIVE_ORDER))
                .map(this::versReponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public MedecinResponse obtenir(Long id) {
        return versReponse(trouver(id));
    }

    @Transactional
    public MedecinResponse creer(MedecinRequest r) {
        String email = r.email().trim().toLowerCase();
        if (utilisateurs.existsByEmail(email)) {
            throw new ApiException(HttpStatus.CONFLICT, "Cet email est déjà utilisé");
        }
        if (r.motDePasse() == null || r.motDePasse().length() < 8) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Le mot de passe doit contenir au moins 8 caractères");
        }
        Medecin m = new Medecin();
        remplir(m, r, email);
        m.setMotDePasse(encodeur.encode(r.motDePasse()));
        return versReponse(medecins.save(m));
    }

    @Transactional
    public MedecinResponse modifier(Long id, MedecinRequest r) {
        Medecin m = trouver(id);
        String email = r.email().trim().toLowerCase();
        if (!email.equalsIgnoreCase(m.getEmail()) && utilisateurs.existsByEmail(email)) {
            throw new ApiException(HttpStatus.CONFLICT, "Cet email est déjà utilisé");
        }
        remplir(m, r, email);
        if (r.motDePasse() != null && !r.motDePasse().isBlank()) {
            if (r.motDePasse().length() < 8) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Le mot de passe doit contenir au moins 8 caractères");
            }
            m.setMotDePasse(encodeur.encode(r.motDePasse()));
        }
        return versReponse(m);
    }

    /** Un médecin qui a des rendez-vous est désactivé (son historique est conservé), sinon il est supprimé. */
    @Transactional
    public String supprimer(Long id) {
        Medecin m = trouver(id);
        if (rendezVous.existsByMedecinId(id)) {
            m.setActif(false);
            return "Médecin désactivé : son historique de rendez-vous est conservé.";
        }
        medecins.delete(m);
        return "Médecin supprimé.";
    }

    private Medecin trouver(Long id) {
        return medecins.findById(id).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Médecin introuvable"));
    }

    private void remplir(Medecin m, MedecinRequest r, String email) {
        Specialite specialite = specialites.findById(r.specialiteId())
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "Spécialité introuvable"));
        Service service = services.findById(r.serviceId())
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "Service introuvable"));
        m.setNom(r.nom().trim());
        m.setPrenom(r.prenom().trim());
        m.setEmail(email);
        m.setTelephone(r.telephone());
        m.setSpecialite(specialite);
        m.setService(service);
        m.setDureeConsultation(r.dureeConsultation() == null ? 30 : r.dureeConsultation());
    }

    private MedecinResponse versReponse(Medecin m) {
        return new MedecinResponse(m.getId(), m.getNom(), m.getPrenom(), m.getEmail(), m.getTelephone(),
                m.getSpecialite().getId(), m.getSpecialite().getNom(),
                m.getService().getId(), m.getService().getNom(),
                m.getDureeConsultation(), m.isActif());
    }
}