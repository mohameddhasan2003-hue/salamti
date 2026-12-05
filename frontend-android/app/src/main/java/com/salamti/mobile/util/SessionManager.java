package com.salamti.mobile.util;

import android.content.Context;
import android.content.SharedPreferences;

import com.salamti.mobile.api.Modeles;

public class SessionManager {

    private static final String FICHIER = "salamti_session";
    private final SharedPreferences prefs;

    public SessionManager(Context contexte) {
        prefs = contexte.getApplicationContext().getSharedPreferences(FICHIER, Context.MODE_PRIVATE);
    }

    /** Enregistre la connexion après un login ou une inscription réussie. */
    public void ouvrir(Modeles.AuthResponse r) {
        prefs.edit()
                .putString("token", r.token)
                .putString("role", r.role)
                .putString("nom", r.nom)
                .putString("prenom", r.prenom)
                .putString("email", r.email)
                .putLong("id", r.id == null ? 0 : r.id)
                .apply();
    }
    /** Met à jour le nom affiché après une modification du profil. */
    public void majIdentite(String nom, String prenom) {
        prefs.edit().putString("nom", nom).putString("prenom", prenom).apply();
    }

    /** Déconnexion : efface tout. */
    public void fermer() {
        prefs.edit().clear().apply();
    }

    public boolean estConnecte() { return getToken() != null; }

    public String getToken()  { return prefs.getString("token", null); }
    public String getRole()   { return prefs.getString("role", null); }
    public String getNom()    { return prefs.getString("nom", ""); }
    public String getPrenom() { return prefs.getString("prenom", ""); }
    public String getEmail()  { return prefs.getString("email", ""); }

    public String getNomComplet() { return (getPrenom() + " " + getNom()).trim(); }
}