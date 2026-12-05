package com.salamti.repository;

import com.salamti.model.Consultation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ConsultationRepository extends JpaRepository<Consultation, Long> {

    Optional<Consultation> findByRendezVousId(Long rendezVousId);

    /** Historique du patient, de la plus récente à la plus ancienne. */
    @Query("select c from Consultation c where c.rendezVous.patient.id = :patientId "
            + "order by c.dateConsultation desc, c.id desc")
    List<Consultation> duPatient(@Param("patientId") Long patientId);
}
