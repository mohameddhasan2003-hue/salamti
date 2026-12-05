package com.salamti.mobile.util;

import android.app.Activity;
import android.view.Menu;
import android.widget.PopupMenu;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.os.LocaleListCompat;

import java.util.Locale;

/** Choix de la langue de l'application : français, anglais ou arabe. */
public final class Langue {

    private Langue() {}

    /** Code de la langue active : "fr", "en" ou "ar" (français par défaut). */
    public static String code() {
        LocaleListCompat l = AppCompatDelegate.getApplicationLocales();
        String c = l.isEmpty() ? Locale.getDefault().getLanguage() : l.get(0).getLanguage();
        if ("en".equals(c) || "ar".equals(c)) return c;
        return "fr";
    }

    private static String nom(String code) {
        switch (code) {
            case "en": return "English";
            case "ar": return "العربية";
            default: return "Français";
        }
    }

    /** Affiche la langue actuelle dans le bouton et ouvre une liste déroulante au clic. */
    public static void brancher(final Activity activite, final TextView bouton) {
        bouton.setText("🌐 " + nom(code()) + " ▾");
        bouton.setOnClickListener(v -> {
            PopupMenu menu = new PopupMenu(activite, bouton);
            final String[] codes = {"fr", "en", "ar"};
            for (int i = 0; i < codes.length; i++) {
                menu.getMenu().add(Menu.NONE, i, i, nom(codes[i]));
            }
            menu.setOnMenuItemClickListener(item -> {
                String choisi = codes[item.getItemId()];
                if (!choisi.equals(code())) {
                    // Android recrée l'écran tout seul dans la nouvelle langue et s'en souvient.
                    AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(choisi));
                }
                return true;
            });
            menu.show();
        });
    }
}
