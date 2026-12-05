package com.salamti.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "ticket")
@Getter
@Setter
public class Ticket {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "rendez_vous_id", nullable = false, unique = true)
    private RendezVous rendezVous;

    @Column(name = "numero", nullable = false, length = 10)
    private String numero;

    @Column(name = "ordre_file", nullable = false)
    private int ordreFile;

    @Enumerated(EnumType.STRING)
    @Column(name = "statut", nullable = false)
    private StatutTicket statut = StatutTicket.EN_ATTENTE;

    @Column(name = "date_emission", nullable = false)
    private LocalDateTime dateEmission = LocalDateTime.now();
}
