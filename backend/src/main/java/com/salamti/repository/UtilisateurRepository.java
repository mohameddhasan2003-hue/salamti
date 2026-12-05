package com.salamti.repository;

import com.salamti.model.Utilisateur;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;

public interface UtilisateurRepository extends JpaRepository<Utilisateur, Long> {
    Optional<Utilisateur> findByEmail(String email);

    boolean existsByEmail(String email);

    boolean existsByEmailAndIdNot(String email, Long id);

    /** Nombre de comptes patients actifs. */
    @Query("select count(p) from Patient p where p.actif = true")
    long compterPatientsActifs();
}
