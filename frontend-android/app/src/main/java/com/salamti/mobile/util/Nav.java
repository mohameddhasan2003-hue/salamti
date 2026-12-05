package com.salamti.mobile.util;

import android.app.Activity;
import android.content.Intent;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.salamti.mobile.EspaceActivity;
import com.salamti.mobile.FileAttenteActivity;
import com.salamti.mobile.MesRendezVousActivity;
import com.salamti.mobile.AgendaAdminActivity;
import com.salamti.mobile.CalendrierActivity;
import com.salamti.mobile.EspaceAdminActivity;
import com.salamti.mobile.FileAdminActivity;
import com.salamti.mobile.FacturesAdminActivity;
import com.salamti.mobile.PlanningActivity;
import com.salamti.mobile.R;
import com.salamti.mobile.ReservationActivity;

/** Barre de navigation du bas de l'espace patient : Accueil, Réserver, Rendez-vous, File d'attente. */
public final class Nav {

    private Nav() {}

    /** @param actif identifiant de l'onglet de cet écran (R.id.nav_accueil, nav_reserver, nav_rdv, nav_file) */
    public static void patient(final Activity activite, final int actif) {
        BottomNavigationView nav = activite.findViewById(R.id.navigation);
        if (nav == null) return;

        nav.getMenu().findItem(R.id.nav_accueil).setTitle(T.t("Accueil"));
        nav.getMenu().findItem(R.id.nav_reserver).setTitle(T.t("Réserver"));
        nav.getMenu().findItem(R.id.nav_rdv).setTitle(T.t("Rendez-vous"));
        nav.getMenu().findItem(R.id.nav_file).setTitle(T.t("File d'attente"));

        nav.setSelectedItemId(actif);
        nav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == actif) return true;

            Intent i;
            if (id == R.id.nav_accueil) {
                // Retour à l'accueil existant : on vide les écrans empilés au-dessus.
                i = new Intent(activite, EspaceActivity.class);
                i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            } else if (id == R.id.nav_reserver) {
                i = new Intent(activite, ReservationActivity.class);
            } else if (id == R.id.nav_rdv) {
                i = new Intent(activite, MesRendezVousActivity.class);
            } else {
                i = new Intent(activite, FileAttenteActivity.class);
            }
            activite.startActivity(i);
            // Depuis un onglet autre que l'accueil, on ferme l'écran : le retour mène toujours à l'accueil.
            if (actif != R.id.nav_accueil) activite.finish();
            return true;
        });
    }

    /** Barre du bas de l'espace médecin : Accueil, Planning, Calendrier. */
    public static void medecin(final Activity activite, final int actif) {
        BottomNavigationView nav = activite.findViewById(R.id.navigation);
        if (nav == null) return;

        nav.getMenu().clear();
        nav.inflateMenu(R.menu.menu_medecin);
        nav.getMenu().findItem(R.id.nav_accueil).setTitle(T.t("Accueil"));
        nav.getMenu().findItem(R.id.nav_planning).setTitle(T.t("Planning"));
        nav.getMenu().findItem(R.id.nav_calendrier).setTitle(T.t("Calendrier"));

        nav.setSelectedItemId(actif);
        nav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == actif) return true;

            Intent i;
            if (id == R.id.nav_accueil) {
                i = new Intent(activite, EspaceActivity.class);
                i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            } else if (id == R.id.nav_planning) {
                i = new Intent(activite, PlanningActivity.class);
            } else {
                i = new Intent(activite, CalendrierActivity.class);
            }
            activite.startActivity(i);
            if (actif != R.id.nav_accueil) activite.finish();
            return true;
        });
    }

    /** Barre du bas de l'espace administrateur : Accueil, Agenda, File d'attente. */
    public static void admin(final Activity activite, final int actif) {
        BottomNavigationView nav = activite.findViewById(R.id.navigation);
        if (nav == null) return;

        nav.getMenu().clear();
        nav.inflateMenu(R.menu.menu_admin);
        nav.getMenu().findItem(R.id.nav_accueil).setTitle(T.t("Accueil"));
        nav.getMenu().findItem(R.id.nav_agenda).setTitle(T.t("Agenda"));
        nav.getMenu().findItem(R.id.nav_file).setTitle(T.t("File d'attente"));
        nav.getMenu().findItem(R.id.nav_factures).setTitle(T.t("Factures"));

        nav.setSelectedItemId(actif);
        nav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == actif) return true;

            Intent i;
            if (id == R.id.nav_accueil) {
                i = new Intent(activite, EspaceAdminActivity.class);
                i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            } else if (id == R.id.nav_agenda) {
                i = new Intent(activite, AgendaAdminActivity.class);
            } else if (id == R.id.nav_factures) {
                i = new Intent(activite, FacturesAdminActivity.class);
            } else {
                i = new Intent(activite, FileAdminActivity.class);
            }
            activite.startActivity(i);
            if (actif != R.id.nav_accueil) activite.finish();
            return true;
        });
    }
}
