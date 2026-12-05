package com.salamti.mobile.util;

import android.app.AlertDialog;
import android.content.Context;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.GregorianCalendar;
import java.util.List;
import java.util.Locale;

/** Fenêtres de sélection : pays (avec recherche) et date de naissance (année, mois, jour). */
public final class Selecteurs {

    private Selecteurs() {}

    public interface PaysChoisi {
        void choisi(Pays pays);
    }

    public interface DateChoisie {
        void choisie(int annee, int mois, int jour);
    }

    private static final String[] MOIS = {
            "Janvier", "Février", "Mars", "Avril", "Mai", "Juin",
            "Juillet", "Août", "Septembre", "Octobre", "Novembre", "Décembre"};

    private static int dp(Context ctx, int valeur) {
        return (int) (valeur * ctx.getResources().getDisplayMetrics().density);
    }

    private static String normaliser(String texte) {
        String s = Normalizer.normalize(texte, Normalizer.Form.NFD);
        return s.replaceAll("\\p{InCombiningDiacriticalMarks}+", "").toLowerCase(Locale.ROOT).trim();
    }

    // ---------------------------------------------------------------- Pays

    public static void pays(final Context ctx, final PaysChoisi ecouteur) {
        LinearLayout conteneur = new LinearLayout(ctx);
        conteneur.setOrientation(LinearLayout.VERTICAL);
        conteneur.setPadding(dp(ctx, 20), dp(ctx, 8), dp(ctx, 20), 0);

        final EditText recherche = new EditText(ctx);
        recherche.setHint(T.t("Rechercher un pays ou un indicatif"));
        recherche.setSingleLine(true);
        recherche.setInputType(InputType.TYPE_CLASS_TEXT);
        conteneur.addView(recherche);

        final ListView liste = new ListView(ctx);
        conteneur.addView(liste, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(ctx, 320)));

        final List<Pays> affiches = new ArrayList<>(Pays.LISTE);
        final ArrayAdapter<String> adapter = new ArrayAdapter<>(
                ctx, android.R.layout.simple_list_item_1, new ArrayList<String>());
        liste.setAdapter(adapter);
        remplir(adapter, affiches);

        final AlertDialog dialogue = new AlertDialog.Builder(ctx)
                .setTitle(T.t("Choisir un pays"))
                .setView(conteneur)
                .setNegativeButton(T.t("Annuler"), null)
                .create();

        recherche.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {}

            @Override
            public void onTextChanged(CharSequence s, int a, int b, int c) {}

            @Override
            public void afterTextChanged(Editable e) {
                String q = normaliser(e.toString());
                String qCode = q.replace("+", "");
                affiches.clear();
                for (Pays p : Pays.LISTE) {
                    boolean parNom = normaliser(p.nom).contains(q) || normaliser(T.t(p.nom)).contains(q);
                    boolean parCode = !qCode.isEmpty() && p.indicatif.replace("+", "").startsWith(qCode);
                    if (q.isEmpty() || parNom || parCode) {
                        affiches.add(p);
                    }
                }
                remplir(adapter, affiches);
            }
        });

        liste.setOnItemClickListener((parent, vue, position, id) -> {
            ecouteur.choisi(affiches.get(position));
            dialogue.dismiss();
        });

        dialogue.show();
    }

    private static void remplir(ArrayAdapter<String> adapter, List<Pays> pays) {
        adapter.clear();
        for (Pays p : pays) {
            adapter.add(p.drapeau() + "   " + T.t(p.nom) + "   " + p.indicatif);
        }
        adapter.notifyDataSetChanged();
    }

    // ---------------------------------------------------------------- Date

    /** Choix en trois étapes : année, puis mois, puis jour. Une date future est impossible. */
    public static void date(final Context ctx, final DateChoisie ecouteur) {
        Calendar auj = Calendar.getInstance();
        final int anneeMax = auj.get(Calendar.YEAR);
        final int moisMax = auj.get(Calendar.MONTH) + 1;
        final int jourMax = auj.get(Calendar.DAY_OF_MONTH);

        String[] annees = new String[121];
        for (int i = 0; i < annees.length; i++) {
            annees[i] = String.valueOf(anneeMax - i);
        }

        AlertDialog dialogue = new AlertDialog.Builder(ctx)
                .setTitle(T.t("Année de naissance"))
                .setItems(annees, (d, i) ->
                        choisirMois(ctx, anneeMax - i, anneeMax, moisMax, jourMax, ecouteur))
                .setNegativeButton(T.t("Annuler"), null)
                .create();
        dialogue.show();
        // La liste s'ouvre autour de l'année 2000 au lieu de l'année en cours.
        dialogue.getListView().setSelection(Math.max(0, anneeMax - 2000));
    }

    private static void choisirMois(final Context ctx, final int annee, final int anneeMax,
                                    final int moisMax, final int jourMax, final DateChoisie ecouteur) {
        int nombre = (annee == anneeMax) ? moisMax : 12;
        String[] noms = new String[nombre];
        for (int k = 0; k < nombre; k++) noms[k] = T.t(MOIS[k]);
        new AlertDialog.Builder(ctx)
                .setTitle(T.f("Mois de naissance (%d)", annee))
                .setItems(noms, (d, i) ->
                        choisirJour(ctx, annee, i + 1, anneeMax, moisMax, jourMax, ecouteur))
                .setNegativeButton(T.t("Annuler"), null)
                .show();
    }

    private static void choisirJour(final Context ctx, final int annee, final int mois,
                                    int anneeMax, int moisMax, int jourMax, final DateChoisie ecouteur) {
        int nombre = new GregorianCalendar(annee, mois - 1, 1).getActualMaximum(Calendar.DAY_OF_MONTH);
        if (annee == anneeMax && mois == moisMax) {
            nombre = jourMax;
        }
        String[] jours = new String[nombre];
        for (int i = 0; i < nombre; i++) {
            jours[i] = String.valueOf(i + 1);
        }
        new AlertDialog.Builder(ctx)
                .setTitle(T.f("Jour (%s %d)", T.t(MOIS[mois - 1]), annee))
                .setItems(jours, (d, i) -> ecouteur.choisie(annee, mois, i + 1))
                .setNegativeButton(T.t("Annuler"), null)
                .show();
    }
}