package com.salamti.service;

import com.salamti.exception.ApiException;
import com.salamti.model.Medecin;
import com.salamti.model.Patient;
import com.salamti.model.Utilisateur;
import com.salamti.repository.UtilisateurRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

/** Retrouve le médecin ou le patient connecté à partir de l'email du jeton. */
@Component
@RequiredArgsConstructor
public class ComptesCourants {

    private final UtilisateurRepository utilisateurs;

    public Medecin medecin(String email) {
        Utilisateur u = trouver(email);
        if (u instanceof Medecin m) {
            return m;
        }
        throw new ApiException(HttpStatus.FORBIDDEN, "Accès réservé aux médecins");
    }

    public Patient patient(String email) {
        Utilisateur u = trouver(email);
        if (u instanceof Patient p) {
            return p;
        }
        throw new ApiException(HttpStatus.FORBIDDEN, "Accès réservé aux patients");
    }

    private Utilisateur trouver(String email) {
        return utilisateurs.findByEmail(email)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Session invalide"));
    }
}
