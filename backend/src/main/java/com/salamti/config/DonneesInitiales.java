package com.salamti.config;

import com.salamti.model.Administrateur;
import com.salamti.repository.UtilisateurRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/** Crée le premier compte administrateur au démarrage s'il n'existe pas encore. */
@Slf4j
@Component
@RequiredArgsConstructor
public class DonneesInitiales implements ApplicationRunner {

    private final UtilisateurRepository utilisateurs;
    private final PasswordEncoder encodeur;

    @Value("${salamti.admin.email}")
    private String emailAdmin;

    @Value("${salamti.admin.password}")
    private String motDePasseAdmin;

    @Override
    public void run(ApplicationArguments args) {
        if (!utilisateurs.existsByEmail(emailAdmin)) {
            Administrateur admin = new Administrateur();
            admin.setNom("Administrateur");
            admin.setPrenom("Salamti");
            admin.setEmail(emailAdmin);
            admin.setMotDePasse(encodeur.encode(motDePasseAdmin));
            utilisateurs.save(admin);
            log.info("Compte administrateur créé : {}", emailAdmin);
        }
    }
}
