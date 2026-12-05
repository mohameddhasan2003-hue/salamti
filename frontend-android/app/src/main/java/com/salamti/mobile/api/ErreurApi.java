package com.salamti.mobile.api;

import com.google.gson.Gson;

import com.salamti.mobile.util.T;

import retrofit2.Response;

public class ErreurApi {

    private ErreurApi() {}

    /** Message d'erreur renvoyé par le serveur ({"message": "..."}), ou un texte par défaut. */
    public static String message(Response<?> reponse) {
        try {
            if (reponse.errorBody() != null) {
                Modeles.Message m = new Gson().fromJson(reponse.errorBody().string(), Modeles.Message.class);
                if (m != null && m.message != null && !m.message.isEmpty()) {
                    return m.message;
                }
            }
        } catch (Exception ignore) {
            // on retombe sur le message par défaut
        }
        if (reponse.code() == 401) return T.t("Session expirée ou identifiants invalides.");
        if (reponse.code() == 403) return T.t("Accès refusé.");
        return T.f("Erreur du serveur (%d).", reponse.code());
    }

    /** Message quand le serveur est injoignable (affiche la vraie cause pour le diagnostic). */
    public static String reseau(Throwable t) {
        return T.t("Impossible de joindre le serveur.") + "\n\n" + T.t("Cause : ") + t.getClass().getSimpleName()
                + "\n" + t.getMessage();
    }
}