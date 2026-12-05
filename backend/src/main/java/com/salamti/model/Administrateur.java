package com.salamti.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Entity
@Table(name = "administrateur")
public class Administrateur extends Utilisateur {
    public Administrateur() {
        setRole(Role.ADMINISTRATEUR);
    }
}
