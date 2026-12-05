package com.salamti.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "jeton_reinitialisation")
@Getter
@Setter
public class JetonReinitialisation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "utilisateur_id", nullable = false)
    private Utilisateur utilisateur;

    @Column(name = "jeton", nullable = false, unique = true, length = 100)
    private String jeton;

    @Column(name = "expiration", nullable = false)
    private LocalDateTime expiration;

    @Column(name = "utilise", nullable = false)
    private boolean utilise = false;
}
