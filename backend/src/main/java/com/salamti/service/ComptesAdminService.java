package com.salamti.service;

import com.salamti.dto.CompteModifRequest;
import com.salamti.dto.CompteRequest;
import com.salamti.dto.CompteResponse;
import com.salamti.exception.ApiException;
import com.salamti.model.Administrateur;
import com.salamti.model.Role;
import com.salamti.model.Utilisateur;
import com.salamti.repository.JetonReinitialisationRepository;
import com.salamti.repository.UtilisateurRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;

/** BF5 : gestion des comptes (liste, recherche, filtre par rôle, création / modification / suppression d'administrateur, activation). */
@Service
@RequiredArgsConstructor
public class ComptesAdminService {

    private final UtilisateurRepository utilisateurs;
    private final JetonReinitialisationRepository jetons;
    private final PasswordEncoder encodeur;

    @Transactional(readOnly = true)
    public List<CompteResponse> lister(String recherche, Role role) {
        String motif = recherche == null ? "" : recherche.trim().toLowerCase();
        return utilisateurs.findAll().stream()
                .filter(u -> role == null || u.getRole() == role)
                .filter(u -> motif.isEmpty()
                        || (u.getNom() + " " + u.getPrenom() + " " + u.getEmail()).toLowerCase().contains(motif))
                .sorted(Comparator.comparing(Utilisateur::getNom, String.CASE_INSENSITIVE_ORDER))
                .map(this::versReponse)
                .toList();
    }

    @Transactional
    public CompteResponse creer(CompteRequest r) {
        if (r.role() != Role.ADMINISTRATEUR) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "Seuls les comptes administrateur se créent ici. Les médecins se créent dans la gestion des médecins, et les patients créent leur compte eux-mêmes.");
        }
        String email = r.email().trim().toLowerCase();
        if (utilisateurs.existsByEmail(email)) {
            throw new ApiException(HttpStatus.CONFLICT, "Cet email est déjà utilisé");
        }
        Administrateur a = new Administrateur();
        a.setNom(r.nom().trim());
        a.setPrenom(r.prenom().trim());
        a.setEmail(email);
        a.setMotDePasse(encodeur.encode(r.motDePasse()));
        return versReponse(utilisateurs.save(a));
    }

    @Transactional
    public CompteResponse changerActif(Long id, boolean actif, String emailConnecte) {
        Utilisateur u = utilisateurs.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Compte introuvable"));
        if (!actif && u.getEmail().equalsIgnoreCase(emailConnecte)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Vous ne pouvez pas désactiver votre propre compte");
        }
        u.setActif(actif);
        return versReponse(u);
    }

    @Transactional
    public CompteResponse modifier(Long id, CompteModifRequest r, String emailConnecte) {
        Utilisateur u = trouverAdministrateur(id,
                "Les médecins se modifient dans la gestion des médecins, et les patients dans leur profil.");
        String email = r.email().trim().toLowerCase();
        if (u.getEmail().equalsIgnoreCase(emailConnecte) && !u.getEmail().equalsIgnoreCase(email)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Vous ne pouvez pas changer l'email de votre propre compte");
        }
        if (utilisateurs.existsByEmailAndIdNot(email, id)) {
            throw new ApiException(HttpStatus.CONFLICT, "Cet email est déjà utilisé");
        }
        u.setNom(r.nom().trim());
        u.setPrenom(r.prenom().trim());
        u.setEmail(email);
        return versReponse(u);
    }

    @Transactional
    public String supprimer(Long id, String emailConnecte) {
        Utilisateur u = trouverAdministrateur(id,
                "Seuls les comptes administrateur se suppriment ici. Un médecin se supprime dans la gestion des médecins.");
        if (u.getEmail().equalsIgnoreCase(emailConnecte)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Vous ne pouvez pas supprimer votre propre compte");
        }
        jetons.deleteByUtilisateurId(id);
        utilisateurs.delete(u);
        return "Administrateur supprimé.";
    }

    private Utilisateur trouverAdministrateur(Long id, String messageAutreRole) {
        Utilisateur u = utilisateurs.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Compte introuvable"));
        if (u.getRole() != Role.ADMINISTRATEUR) {
            throw new ApiException(HttpStatus.BAD_REQUEST, messageAutreRole);
        }
        return u;
    }

    private CompteResponse versReponse(Utilisateur u) {
        return new CompteResponse(u.getId(), u.getNom(), u.getPrenom(), u.getEmail(), u.getTelephone(),
                u.getRole().name(), u.isActif());
    }
}