package com.salamti.repository;

import com.salamti.model.Disponibilite;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface DisponibiliteRepository extends JpaRepository<Disponibilite, Long> {

    /** Créneaux saisis par le médecin pour une date. */
    List<Disponibilite> findByMedecinIdAndDateDispoAndActifTrueOrderByHeureDebutAsc(Long medecinId, LocalDate date);

    /** Médecins actifs qui ont saisi au moins un créneau ce jour-là (médecins « en service »). */
    @Query("select count(distinct d.medecin.id) from Disponibilite d where d.dateDispo = :date and d.actif = true "
            + "and d.medecin.actif = true")
    long compterMedecinsEnService(@Param("date") LocalDate date);
}
