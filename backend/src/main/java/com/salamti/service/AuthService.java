package com.salamti.service;

import com.salamti.dto.*;
import com.salamti.exception.ApiException;
import com.salamti.model.JetonReinitialisation;
import com.salamti.model.Patient;
import com.salamti.model.Utilisateur;
import com.salamti.repository.JetonReinitialisationRepository;
import com.salamti.repository.UtilisateurRepository;
import com.salamti.security.JwtService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

    private static final int DUREE_JETON_MINUTES = 30;

    private final UtilisateurRepository utilisateurs;
    private final JetonReinitialisationRepository jetons;
    private final PasswordEncoder encodeur;
    private final JwtService jwtService;

    /** BF1 : authentification avec le rôle du compte. */
    public AuthResponse connecter(LoginRequest requete) {
        Utilisateur u = utilisateurs.findByEmail(requete.email().trim().toLowerCase())
                .filter(c -> encodeur.matches(requete.motDePasse(), c.getMotDePasse()))
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Email ou mot de passe incorrect"));
        if (!u.isActif()) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Ce compte est désactivé");
        }
        return reponse(u);
    }

    /** BF17 : création d'un compte patient. */
    @Transactional
    public AuthResponse inscrire(RegisterRequest requete) {
        String email = requete.email().trim().toLowerCase();
        if (utilisateurs.existsByEmail(email)) {
            throw new ApiException(HttpStatus.CONFLICT, "Cet email est déjà utilisé");
        }
        Patient p = new Patient();
        p.setNom(requete.nom().trim());
        p.setPrenom(requete.prenom().trim());
        p.setEmail(email);
        p.setMotDePasse(encodeur.encode(requete.motDePasse()));
        p.setTelephone(requete.telephone());
        p.setDateNaissance(requete.dateNaissance());
        return reponse(utilisateurs.save(p));
    }

    /** BF3 : demande de réinitialisation. La réponse est identique que le compte existe ou non. */
    @Transactional
    public void demanderReinitialisation(String emailBrut) {
        utilisateurs.findByEmail(emailBrut.trim().toLowerCase()).ifPresent(u -> {
            JetonReinitialisation j = new JetonReinitialisation();
            j.setUtilisateur(u);
            j.setJeton(UUID.randomUUID().toString());
            j.setExpiration(LocalDateTime.now().plusMinutes(DUREE_JETON_MINUTES));
            jetons.save(j);
            // TODO : envoyer ce lien par email (JavaMailSender). En développement, il s'affiche dans la console.
            log.info("Lien de réinitialisation pour {} : salamti://reinitialiser?jeton={}", u.getEmail(), j.getJeton());
        });
    }

    @Transactional
    public void reinitialiser(ResetPasswordRequest requete) {
        JetonReinitialisation j = jetons.findByJeton(requete.jeton())
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "Lien invalide"));
        if (j.isUtilise() || j.getExpiration().isBefore(LocalDateTime.now())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Lien expiré ou déjà utilisé");
        }
        j.getUtilisateur().setMotDePasse(encodeur.encode(requete.nouveauMotDePasse()));
        j.setUtilise(true);
    }

    private AuthResponse reponse(Utilisateur u) {
        return new AuthResponse(jwtService.generer(u), u.getRole().name(), u.getId(), u.getNom(), u.getPrenom(), u.getEmail());
    }
}
