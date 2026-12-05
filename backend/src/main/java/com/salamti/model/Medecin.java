package com.salamti.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "medecin")
@Getter
@Setter
public class Medecin extends Utilisateur {

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "specialite_id", nullable = false)
    private Specialite specialite;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "service_id", nullable = false)
    private Service service;

    @Column(name = "duree_consultation", nullable = false)
    private int dureeConsultation = 30;

    public Medecin() {
        setRole(Role.MEDECIN);
    }
}
