package com.salamti.repository;

import com.salamti.model.StatutTicket;
import com.salamti.model.Ticket;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface TicketRepository extends JpaRepository<Ticket, Long> {

    Optional<Ticket> findByRendezVousId(Long rendezVousId);

    @Query("select t from Ticket t where t.rendezVous.medecin.id = :medecinId and t.rendezVous.dateRdv = :date "
            + "and t.statut in :statuts order by t.rendezVous.heureDebut")
    List<Ticket> duMedecin(@Param("medecinId") Long medecinId, @Param("date") LocalDate date,
                           @Param("statuts") Collection<StatutTicket> statuts);

    @Query("select count(t) from Ticket t where t.rendezVous.medecin.id = :medecinId and t.rendezVous.dateRdv = :date")
    long compterDuJour(@Param("medecinId") Long medecinId, @Param("date") LocalDate date);

    /** Tickets actifs du patient à partir d'une date (aujourd'hui et jours à venir), dans l'ordre chronologique. */
    @Query("select t from Ticket t where t.rendezVous.patient.id = :patientId and t.rendezVous.dateRdv >= :date "
            + "and t.statut in :statuts order by t.rendezVous.dateRdv, t.rendezVous.heureDebut")
    List<Ticket> duPatient(@Param("patientId") Long patientId, @Param("date") LocalDate date,
                           @Param("statuts") Collection<StatutTicket> statuts);

    @Query("select t from Ticket t where t.rendezVous.dateRdv = :date and t.statut in :statuts")
    List<Ticket> duJour(@Param("date") LocalDate date, @Param("statuts") Collection<StatutTicket> statuts);
}
