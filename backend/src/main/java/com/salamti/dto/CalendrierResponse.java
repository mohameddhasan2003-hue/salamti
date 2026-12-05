package com.salamti.dto;

import java.util.List;

public record CalendrierResponse(int dureeConsultation, List<HoraireResponse> horaires) {
}
