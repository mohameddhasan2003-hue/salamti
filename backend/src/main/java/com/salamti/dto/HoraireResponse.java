package com.salamti.dto;

import com.salamti.model.JourSemaine;

import java.time.LocalTime;

public record HoraireResponse(Long id, JourSemaine jour, LocalTime heureDebut, LocalTime heureFin) {
}
