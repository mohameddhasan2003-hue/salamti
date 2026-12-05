package com.salamti.service;

import com.salamti.dto.MotDePasseRequest;
import com.salamti.dto.ProfilResponse;
import com.salamti.dto.ProfilUpdateRequest;
import com.salamti.exception.ApiException;
import com.salamti.model.Patient;
import com.salamti.model.Utilisateur;
import com.salamti.repository.UtilisateurRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** BF4 et BF18 : consulter et modifier son profil, changer son mot de passe (les trois rôles). */
@Service
@RequiredArgsConstructor
public class ProfilService {

    private final UtilisateurRepository utilisateurs;
    private final PasswordEncoder encodeur;

    @Transactional(readOnly = true)
    public ProfilResponse moi(String email) {
        return versReponse(trouver(email));
    }

    @Transactional
    public ProfilResponse modifier(String email, ProfilUpdateRequest r) {
        Utilisateur u = trouver(email);
        u.setNom(r.nom().trim());
        u.setPrenom(r.prenom().trim());
        u.setTelephone(r.telephone());
        u.setPhoto(r.photo());
        if (u instanceof Patient p) {
            p.setDateNaissance(r.dateNaissance());
            p.setAllergies(r.allergies());
        }
        return versReponse(u);
    }

    @Transactional
    public void changerMotDePasse(String email, MotDePasseRequest r) {
        Utilisateur u = trouver(email);
        if (!encodeur.matches(r.ancienMotDePasse(), u.getMotDePasse())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "L'ancien mot de passe est incorrect");
        }
        u.setMotDePasse(encodeur.encode(r.nouveauMotDePasse()));
    }

    private Utilisateur trouver(String email) {
        return utilisateurs.findByEmail(email)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Session invalide"));
    }

    private ProfilResponse versReponse(Utilisateur u) {
        Patient p = u instanceof Patient ? (Patient) u : null;
        return new ProfilResponse(u.getId(), u.getNom(), u.getPrenom(), u.getEmail(), u.getTelephone(), u.getPhoto(),
                u.getRole().name(), p == null ? null : p.getDateNaissance(), p == null ? null : p.getAllergies());
    }
}