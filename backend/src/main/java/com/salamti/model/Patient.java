package com.salamti.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;

@Entity
@Table(name = "patient")
@Getter
@Setter
public class Patient extends Utilisateur {

    @Column(name = "date_naissance")
    private LocalDate dateNaissance;

    @Column(name = "allergies", length = 500)
    private String allergies;

    public Patient() {
        setRole(Role.PATIENT);
    }
}
