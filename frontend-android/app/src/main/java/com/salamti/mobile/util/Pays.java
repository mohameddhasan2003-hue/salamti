package com.salamti.mobile.util;

import java.util.Arrays;
import java.util.List;

/** Un pays avec son indicatif téléphonique et la longueur de ses numéros. */
public final class Pays {

    public final String nom;
    public final String iso;
    public final String indicatif;
    public final int min;
    public final int max;

    public Pays(String nom, String iso, String indicatif, int min, int max) {
        this.nom = nom;
        this.iso = iso;
        this.indicatif = indicatif;
        this.min = min;
        this.max = max;
    }

    /** Drapeau en emoji, construit à partir du code pays (TN -> 🇹🇳). */
    public String drapeau() {
        int a = 0x1F1E6 + (iso.charAt(0) - 'A');
        int b = 0x1F1E6 + (iso.charAt(1) - 'A');
        return new String(Character.toChars(a)) + new String(Character.toChars(b));
    }

    /** Exemple : "🇹🇳 +216" */
    public String etiquette() {
        return drapeau() + " " + indicatif;
    }

    public static final Pays TUNISIE = new Pays("Tunisie", "TN", "+216", 8, 8);

    public static final List<Pays> LISTE = Arrays.asList(
            TUNISIE,
            new Pays("Algérie", "DZ", "+213", 9, 9),
            new Pays("Maroc", "MA", "+212", 9, 9),
            new Pays("Libye", "LY", "+218", 9, 10),
            new Pays("Égypte", "EG", "+20", 10, 10),
            new Pays("Mauritanie", "MR", "+222", 8, 8),
            new Pays("Niger", "NE", "+227", 8, 8),
            new Pays("Nigeria", "NG", "+234", 10, 11),
            new Pays("Mali", "ML", "+223", 8, 8),
            new Pays("Sénégal", "SN", "+221", 9, 9),
            new Pays("Côte d'Ivoire", "CI", "+225", 10, 10),
            new Pays("Burkina Faso", "BF", "+226", 8, 8),
            new Pays("Tchad", "TD", "+235", 8, 8),
            new Pays("Cameroun", "CM", "+237", 9, 9),
            new Pays("Bénin", "BJ", "+229", 8, 10),
            new Pays("Togo", "TG", "+228", 8, 8),
            new Pays("Guinée", "GN", "+224", 9, 9),
            new Pays("France", "FR", "+33", 9, 9),
            new Pays("Belgique", "BE", "+32", 8, 9),
            new Pays("Suisse", "CH", "+41", 9, 9),
            new Pays("Allemagne", "DE", "+49", 10, 11),
            new Pays("Italie", "IT", "+39", 9, 10),
            new Pays("Espagne", "ES", "+34", 9, 9),
            new Pays("Portugal", "PT", "+351", 9, 9),
            new Pays("Pays-Bas", "NL", "+31", 9, 9),
            new Pays("Royaume-Uni", "GB", "+44", 10, 10),
            new Pays("États-Unis", "US", "+1", 10, 10),
            new Pays("Canada", "CA", "+1", 10, 10),
            new Pays("Arabie saoudite", "SA", "+966", 9, 9),
            new Pays("Émirats arabes unis", "AE", "+971", 9, 9),
            new Pays("Qatar", "QA", "+974", 8, 8),
            new Pays("Koweït", "KW", "+965", 8, 8),
            new Pays("Turquie", "TR", "+90", 10, 10)
    );
}