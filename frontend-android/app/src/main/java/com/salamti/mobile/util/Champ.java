package com.salamti.mobile.util;

import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;

import com.salamti.mobile.R;

/** Un champ de saisie avec son message d'erreur et son contour rouge. */
public class Champ {

    /** Retourne le message d'erreur, ou null si la valeur est correcte. */
    public interface Regle {
        String verifier(String texte);
    }

    private final EditText saisie;
    private final View boite;
    private final TextView erreur;
    private final Regle regle;
    private boolean touche = false;

    /**
     * @param saisie le champ de texte
     * @param boite  la vue qui porte le contour (le champ lui-même, ou son conteneur pour le mot de passe)
     * @param erreur le texte d'erreur placé au-dessus du champ
     * @param regle  la règle de validation
     */
    public Champ(EditText saisie, View boite, TextView erreur, Regle regle) {
        this.saisie = saisie;
        this.boite = boite;
        this.erreur = erreur;
        this.regle = regle;

        saisie.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {}

            @Override
            public void afterTextChanged(Editable e) {
                if (touche) {
                    afficher(Champ.this.regle.verifier(e.toString()));
                }
            }
        });

        // L'erreur apparaît quand l'utilisateur quitte le champ.
        saisie.setOnFocusChangeListener((v, focus) -> {
            if (!focus) {
                valider();
            }
        });
    }

    /** Vérifie le champ, affiche l'erreur éventuelle et retourne true si tout est correct. */
    public boolean valider() {
        touche = true;
        String message = regle.verifier(saisie.getText().toString());
        afficher(message);
        return message == null;
    }

    /** Place le curseur dans ce champ. */
    public void focaliser() {
        saisie.requestFocus();
    }

    private void afficher(String message) {
        if (message == null) {
            erreur.setVisibility(View.GONE);
            boite.setBackgroundResource(R.drawable.fond_champ);
        } else {
            erreur.setText(message);
            erreur.setVisibility(View.VISIBLE);
            boite.setBackgroundResource(R.drawable.fond_champ_erreur);
        }
    }
}