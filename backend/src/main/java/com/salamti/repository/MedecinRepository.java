package com.salamti.repository;

import com.salamti.model.Medecin;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MedecinRepository extends JpaRepository<Medecin, Long> {
    long countBySpecialiteId(Long specialiteId);

    long countByServiceId(Long serviceId);

    List<Medecin> findByActifTrue();

    long countByActifTrue();
}
