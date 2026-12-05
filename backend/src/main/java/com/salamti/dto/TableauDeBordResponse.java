package com.salamti.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

/** US22 : chiffres clés de la clinique pour une journée (montants en DT). */
public record TableauDeBordResponse(LocalDate date, long patients, long medecinsActifs, long medecinsEnService,
                                    long rdvTotal, long rdvConfirmes, long rdvTermines, long rdvAnnules,
                                    long facturesNombre, long facturesPayees, long facturesImpayees,
                                    BigDecimal montantEncaisse, BigDecimal montantImpaye,
                                    long fileEnAttente, long fileEnConsultation) {
}
