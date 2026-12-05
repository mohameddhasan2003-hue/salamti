package com.salamti.repository;

import com.salamti.model.JetonReinitialisation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface JetonReinitialisationRepository extends JpaRepository<JetonReinitialisation, Long> {
    Optional<JetonReinitialisation> findByJeton(String jeton);

    void deleteByUtilisateurId(Long utilisateurId);
}
