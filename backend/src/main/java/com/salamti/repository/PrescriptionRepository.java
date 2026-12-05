package com.salamti.repository;

import com.salamti.model.Prescription;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface PrescriptionRepository extends JpaRepository<Prescription, Long> {

    Optional<Prescription> findByConsultationId(Long consultationId);

    @Query("select p from Prescription p where p.consultation.rendezVous.patient.id = :patientId "
            + "order by p.dateEmission desc, p.id desc")
    List<Prescription> duPatient(@Param("patientId") Long patientId);
}
