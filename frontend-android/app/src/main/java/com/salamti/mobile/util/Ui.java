package com.salamti.mobile.util;

import android.app.Activity;
import android.content.Intent;
import android.text.method.HideReturnsTransformationMethod;
import android.text.method.PasswordTransformationMethod;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;

import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import com.salamti.mobile.EspaceActivity;

public final class Ui {

    private Ui() {}

    /** Ajoute la hauteur de la barre d'état (haut) et de navigation (bas) au padding de la vue. */
    public static void margesSysteme(final View vue, final boolean haut, final boolean bas) {
        final int pg = vue.getPaddingLeft();
        final int ph = vue.getPaddingTop();
        final int pd = vue.getPaddingRight();
        final int pb = vue.getPaddingBottom();
        ViewCompat.setOnApplyWindowInsetsListener(vue, (v, insets) -> {
            Insets b = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(pg, ph + (haut ? b.top : 0), pd, pb + (bas ? b.bottom : 0));
            return insets;
        });
    }

    /** Branche l'icône œil : affiche ou masque le mot de passe. */
    public static void brancherOeil(final EditText champ, final ImageView oeil) {
        oeil.setOnClickListener(new View.OnClickListener() {
            private boolean visible = false;

            @Override
            public void onClick(View v) {
                visible = !visible;
                champ.setTransformationMethod(visible
                        ? HideReturnsTransformationMethod.getInstance()
                        : PasswordTransformationMethod.getInstance());
                champ.setSelection(champ.getText().length());
            }
        });
    }

    /** Ouvre l'espace de l'utilisateur connecté en vidant l'historique des écrans. */
    public static void allerEspace(Activity activite) {
        Intent i = new Intent(activite, EspaceActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        activite.startActivity(i);
    }

    /**
     * Couleur des icônes de la barre d'état (heure, batterie) : claires sur un en-tête foncé,
     * sombres sur un fond clair.
     */
    public static void iconesStatut(Activity activite, boolean claires) {
        WindowCompat.getInsetsController(activite.getWindow(), activite.getWindow().getDecorView())
                .setAppearanceLightStatusBars(!claires);
    }
}
