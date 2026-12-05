package com.salamti.repository;

import com.salamti.model.RendezVous;
import com.salamti.model.StatutRendezVous;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

public interface RendezVousRepository extends JpaRepository<RendezVous, Long> {
    boolean existsByMedecinId(Long medecinId);

    boolean existsByMedecinIdAndPatientIdAndStatutNot(Long medecinId, Long patientId, StatutRendezVous statut);

    Optional<RendezVous> findFirstByMedecinIdAndPatientIdAndStatutNotOrderByDateRdvDescHeureDebutDesc(
            Long medecinId, Long patientId, StatutRendezVous statut);

    List<RendezVous> findByMedecinIdAndDateRdvAndStatutNot(Long medecinId, LocalDate date, StatutRendezVous statut);

    List<RendezVous> findByDateRdvOrderByHeureDebutAsc(LocalDate date);

    List<RendezVous> findByMedecinIdAndDateRdvOrderByHeureDebutAsc(Long medecinId, LocalDate date);

    List<RendezVous> findByPatientIdOrderByDateRdvAscHeureDebutAsc(Long patientId);

    /** Le patient a-t-il déjà un rendez-vous (non annulé) qui chevauche cette plage ? */
    @Query("select count(r) > 0 from RendezVous r where r.patient.id = :patientId and r.dateRdv = :date "
            + "and r.statut <> com.salamti.model.StatutRendezVous.ANNULE "
            + "and r.heureDebut < :fin and r.heureFin > :debut")
    boolean patientOccupe(@Param("patientId") Long patientId, @Param("date") LocalDate date,
                          @Param("debut") LocalTime debut, @Param("fin") LocalTime fin);

    /** Nombre de rendez-vous d'un jour, par statut. */
    @Query("select r.statut, count(r) from RendezVous r where r.dateRdv = :date group by r.statut")
    List<Object[]> compterParStatut(@Param("date") LocalDate date);
}
