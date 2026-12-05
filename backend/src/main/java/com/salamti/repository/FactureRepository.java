package com.salamti.repository;

import com.salamti.model.Facture;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface FactureRepository extends JpaRepository<Facture, Long> {

    Optional<Facture> findByConsultationId(Long consultationId);

    /** Factures d'un patient, de la plus récente à la plus ancienne. */
    @Query("select f from Facture f where f.consultation.rendezVous.patient.id = :patientId "
            + "order by f.dateEmission desc, f.id desc")
    List<Facture> duPatient(@Param("patientId") Long patientId);

    /** Factures émises entre deux instants (début inclus, fin exclue). */
    @Query("select f from Facture f where f.dateEmission >= :debut and f.dateEmission < :fin "
            + "order by f.dateEmission desc, f.id desc")
    List<Facture> entre(@Param("debut") LocalDateTime debut, @Param("fin") LocalDateTime fin);
}
