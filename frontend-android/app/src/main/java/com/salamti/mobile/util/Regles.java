package com.salamti.mobile.util;

import android.text.InputFilter;

import java.util.regex.Pattern;

/** Règles de validation et filtres de saisie. */
public final class Regles {

    private Regles() {}

    private static final Pattern NOM = Pattern.compile("^\\p{L}+([ '\\-]\\p{L}+)*$");
    private static final Pattern EMAIL =
            Pattern.compile("^[A-Za-z0-9._%+\\-]+@[A-Za-z0-9\\-]+(\\.[A-Za-z0-9\\-]+)+$");

    /** Filtre de saisie : lettres, espace, tiret et apostrophe uniquement. */
    public static final InputFilter LETTRES = (source, start, end, dest, dstart, dend) -> {
        StringBuilder propre = new StringBuilder();
        for (int i = start; i < end; i++) {
            char c = source.charAt(i);
            if (Character.isLetter(c) || c == ' ' || c == '-' || c == '\'') {
                propre.append(c);
            }
        }
        return propre.length() == end - start ? null : propre.toString();
    };

    /** Filtre de saisie : chiffres et espaces uniquement (l'indicatif est choisi à part). */
    public static final InputFilter CHIFFRES = (source, start, end, dest, dstart, dend) -> {
        StringBuilder propre = new StringBuilder();
        for (int i = start; i < end; i++) {
            char c = source.charAt(i);
            if (Character.isDigit(c) || c == ' ') {
                propre.append(c);
            }
        }
        return propre.length() == end - start ? null : propre.toString();
    };

    /** Prénom ou nom. libelle = "prénom" ou "nom". */
    public static String nom(String texte, String libelle) {
        String t = texte.trim();
        if (t.isEmpty()) return T.t("Le " + libelle + " est obligatoire.");
        if (t.length() < 2) return T.t("Le " + libelle + " doit contenir au moins 2 lettres.");
        if (!NOM.matcher(t).matches()) return T.t("Le " + libelle + " ne doit contenir que des lettres.");
        return null;
    }

    public static String email(String texte) {
        String t = texte.trim();
        if (t.isEmpty()) return T.t("L'email est obligatoire.");
        if (!EMAIL.matcher(t).matches()) return T.t("Adresse email invalide (ex. nom@domaine.tn).");
        return null;
    }

    /** Chiffres du numéro, sans espaces ni 0 initial (sauf pour la Tunisie). */
    public static String chiffresNational(String texte, Pays pays) {
        String chiffres = texte.replaceAll("[^0-9]", "");
        if (!"TN".equals(pays.iso) && chiffres.startsWith("0")) {
            chiffres = chiffres.substring(1);
        }
        return chiffres;
    }

    /** Numéro obligatoire, dont la longueur dépend du pays choisi. */
    public static String telephone(String texte, Pays pays) {
        String chiffres = chiffresNational(texte, pays);
        if (chiffres.isEmpty()) return T.t("Le numéro de téléphone est obligatoire.");
        if (chiffres.length() < pays.min || chiffres.length() > pays.max) {
            String attendu = pays.min == pays.max
                    ? T.f("%d chiffres", pays.min)
                    : T.f("entre %d et %d chiffres", pays.min, pays.max);
            return T.f("Numéro invalide : %s attendus pour %s.", attendu, T.t(pays.nom));
        }
        return null;
    }

    /** Nouveau mot de passe : 8 caractères minimum, au moins une lettre et un chiffre. */
    public static String motDePasse(String texte) {
        if (texte.isEmpty()) return T.t("Le mot de passe est obligatoire.");
        if (texte.length() < 8) return T.t("Le mot de passe doit contenir au moins 8 caractères.");
        boolean lettre = false;
        boolean chiffre = false;
        for (int i = 0; i < texte.length(); i++) {
            char c = texte.charAt(i);
            if (Character.isLetter(c)) lettre = true;
            if (Character.isDigit(c)) chiffre = true;
        }
        if (!lettre || !chiffre) return T.t("Il doit contenir au moins une lettre et un chiffre.");
        return null;
    }

    /** Champ simplement obligatoire (ex. mot de passe à la connexion, date de naissance). */
    public static String requis(String texte, String message) {
        return texte.trim().isEmpty() ? message : null;
    }
}