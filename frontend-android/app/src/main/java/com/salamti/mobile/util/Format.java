package com.salamti.mobile.util;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

/** Dates et heures : le serveur envoie "2026-11-20" et "21:00:00", l'écran affiche un texte lisible. */
public final class Format {

    /** Même fuseau que le serveur (le jour d'un rendez-vous est celui de la Tunisie). */
    private static final TimeZone TUNIS = TimeZone.getTimeZone("Africa/Tunis");

    private Format() {}

    private static Locale lieu() {
        String c = Langue.code();
        // Chiffres 0-9 même en arabe, pour que les heures restent lisibles.
        return Locale.forLanguageTag("ar".equals(c) ? "ar-u-nu-latn" : c);
    }

    private static SimpleDateFormat modele(String motif, Locale lieu) {
        SimpleDateFormat f = new SimpleDateFormat(motif, lieu);
        f.setTimeZone(TUNIS);
        return f;
    }

    /** Aujourd'hui à Tunis. */
    public static Calendar aujourdhui() {
        return Calendar.getInstance(TUNIS);
    }

    /** "2026-11-20" pour un jour donné. */
    public static String dateIso(Calendar c) {
        return modele("yyyy-MM-dd", Locale.US).format(c.getTime());
    }

    /** Jour de la semaine abrégé : "ven." / "Fri" / "الجمعة". */
    public static String jourCourt(Calendar c) {
        return modele("EEE", lieu()).format(c.getTime());
    }

    /** "vendredi 20 novembre 2026" à partir de "2026-11-20". */
    public static String dateLongue(String iso) {
        if (iso == null) return "";
        try {
            Date d = modele("yyyy-MM-dd", Locale.US).parse(iso);
            return modele("EEEE d MMMM yyyy", lieu()).format(d);
        } catch (ParseException e) {
            return iso;
        }
    }

    /** "21:00:00" devient "21:00". */
    public static String heure(String h) {
        if (h == null) return "";
        return h.length() >= 5 ? h.substring(0, 5) : h;
    }

    /** "23" à partir de "2026-11-23". */
    public static String jourNum(String iso) {
        return formater(iso, "d");
    }

    /** "nov." à partir de "2026-11-23". */
    public static String moisCourt(String iso) {
        return formater(iso, "MMM");
    }

    /** "lun." à partir de "2026-11-23". */
    public static String jourSemaine(String iso) {
        return formater(iso, "EEE");
    }

    private static String formater(String iso, String motif) {
        if (iso == null) return "";
        try {
            Date d = modele("yyyy-MM-dd", Locale.US).parse(iso);
            return modele(motif, lieu()).format(d);
        } catch (ParseException e) {
            return "";
        }
    }

    /** Initiales d'un prénom et d'un nom : "Sami Ben Ali" donne "SB". */
    public static String initiales(String prenom, String nom) {
        String a = prenom == null || prenom.trim().isEmpty() ? "" : prenom.trim().substring(0, 1);
        String b = nom == null || nom.trim().isEmpty() ? "" : nom.trim().substring(0, 1);
        String r = (a + b).toUpperCase();
        return r.isEmpty() ? "?" : r;
    }

    /** Statut d'un rendez-vous ou d'un ticket, traduit. */
    public static String statut(String s) {
        if (s == null) return "";
        switch (s) {
            case "CONFIRME": return T.t("Confirmé");
            case "ANNULE": return T.t("Annulé");
            case "TERMINE": return T.t("Terminé");
            case "EN_ATTENTE": return T.t("En attente");
            case "EN_COURS": return T.t("En consultation");
            default: return s;
        }
    }

    /** "40,000 DT" (trois décimales, comme la base). */
    public static String montant(double v) {
        return String.format(Locale.US, "%.3f", v).replace('.', ',') + " DT";
    }

    /** "samedi 22 novembre 2026 · 16:11" à partir de "2026-11-22T16:11:05". */
    public static String dateHeure(String iso) {
        if (iso == null || iso.length() < 10) return "";
        String j = dateLongue(iso.substring(0, 10));
        return iso.length() >= 16 ? j + " · " + iso.substring(11, 16) : j;
    }
}
