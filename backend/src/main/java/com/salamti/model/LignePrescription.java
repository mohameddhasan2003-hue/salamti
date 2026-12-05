package com.salamti.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "ligne_prescription")
@Getter
@Setter
public class LignePrescription {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "prescription_id", nullable = false)
    private Prescription prescription;

    @Column(name = "medicament", nullable = false, length = 150)
    private String medicament;

    @Column(name = "posologie", nullable = false, length = 100)
    private String posologie;

    @Column(name = "duree", nullable = false, length = 50)
    private String duree;
}
