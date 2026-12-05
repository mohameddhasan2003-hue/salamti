package com.salamti.mobile;

import com.salamti.mobile.util.Langue;
import com.salamti.mobile.util.T;

import android.content.Intent;
import android.os.Bundle;
import android.text.InputFilter;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.salamti.mobile.api.ApiClient;
import com.salamti.mobile.api.ErreurApi;
import com.salamti.mobile.api.Modeles;
import com.salamti.mobile.util.Champ;
import com.salamti.mobile.util.Pays;
import com.salamti.mobile.util.Regles;
import com.salamti.mobile.util.Selecteurs;
import com.salamti.mobile.util.SessionManager;
import com.salamti.mobile.util.Ui;

import java.util.Locale;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class InscriptionActivity extends AppCompatActivity {

    private EditText champPrenom, champNom, champEmail, champTelephone, champDate, champMotDePasse;
    private TextView indicatif, erreur;
    private MaterialButton bouton;
    private Champ champValidationTelephone, champValidationDate;
    private Champ[] champs;

    /** Pays choisi pour l'indicatif du téléphone (Tunisie par défaut). */
    private Pays paysChoisi = Pays.TUNISIE;

    /** Date choisie au format attendu par le serveur : AAAA-MM-JJ. */
    private String dateIso = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_inscription);
        Ui.margesSysteme(findViewById(R.id.racine), true, true);
        Langue.brancher(this, findViewById(R.id.langue));

        champPrenom = findViewById(R.id.champPrenom);
        champNom = findViewById(R.id.champNom);
        champEmail = findViewById(R.id.champEmail);
        champTelephone = findViewById(R.id.champTelephone);
        champDate = findViewById(R.id.champDate);
        champMotDePasse = findViewById(R.id.champMotDePasse);
        indicatif = findViewById(R.id.indicatif);
        erreur = findViewById(R.id.erreur);
        bouton = findViewById(R.id.btnValider);

        // Filtres de saisie : lettres pour les noms, chiffres pour le téléphone.
        champPrenom.setFilters(new InputFilter[]{Regles.LETTRES, new InputFilter.LengthFilter(50)});
        champNom.setFilters(new InputFilter[]{Regles.LETTRES, new InputFilter.LengthFilter(50)});
        champTelephone.setFilters(new InputFilter[]{Regles.CHIFFRES, new InputFilter.LengthFilter(16)});

        // Validation champ par champ.
        champValidationTelephone = new Champ(champTelephone, findViewById(R.id.boiteTelephone),
                (TextView) findViewById(R.id.erreurTelephone),
                t -> Regles.telephone(t, paysChoisi));
        champValidationDate = new Champ(champDate, champDate,
                (TextView) findViewById(R.id.erreurDate),
                t -> Regles.requis(t, T.t("La date de naissance est obligatoire.")));

        champs = new Champ[]{
                new Champ(champPrenom, champPrenom, (TextView) findViewById(R.id.erreurPrenom),
                        t -> Regles.nom(t, "prénom")),
                new Champ(champNom, champNom, (TextView) findViewById(R.id.erreurNom),
                        t -> Regles.nom(t, "nom")),
                new Champ(champEmail, champEmail, (TextView) findViewById(R.id.erreurEmail),
                        Regles::email),
                champValidationTelephone,
                champValidationDate,
                new Champ(champMotDePasse, findViewById(R.id.boiteMotDePasse),
                        (TextView) findViewById(R.id.erreurMotDePasse), Regles::motDePasse)
        };

        Ui.brancherOeil(champMotDePasse, (ImageView) findViewById(R.id.oeil));

        // Sélecteur de pays pour l'indicatif.
        indicatif.setText(paysChoisi.etiquette() + " ▾");
        indicatif.setOnClickListener(v -> Selecteurs.pays(this, pays -> {
            paysChoisi = pays;
            indicatif.setText(pays.etiquette() + " ▾");
            if (!champTelephone.getText().toString().trim().isEmpty()) {
                champValidationTelephone.valider();
            }
        }));

        // Date de naissance : année, puis mois, puis jour.
        champDate.setOnClickListener(v -> Selecteurs.date(this, (annee, mois, jour) -> {
            dateIso = String.format(Locale.US, "%04d-%02d-%02d", annee, mois, jour);
            champDate.setText(String.format(Locale.FRANCE, "%02d/%02d/%04d", jour, mois, annee));
            champValidationDate.valider();
        }));

        findViewById(R.id.btnRetour).setOnClickListener(v -> finish());
        findViewById(R.id.lienConnexion).setOnClickListener(v -> {
            startActivity(new Intent(this, ConnexionActivity.class));
            finish();
        });

        bouton.setOnClickListener(v -> creerCompte());
    }

    private void creerCompte() {
        erreur.setVisibility(View.GONE);

        // Vérifie tous les champs ; le curseur va sur le premier champ en erreur.
        Champ premierEnErreur = null;
        for (Champ c : champs) {
            if (!c.valider() && premierEnErreur == null) {
                premierEnErreur = c;
            }
        }
        if (premierEnErreur != null) {
            premierEnErreur.focaliser();
            return;
        }

        String prenom = champPrenom.getText().toString().trim();
        String nom = champNom.getText().toString().trim();
        String email = champEmail.getText().toString().trim();
        String motDePasse = champMotDePasse.getText().toString();
        // Numéro complet : indicatif + chiffres (ex. +21623265641).
        String telephone = paysChoisi.indicatif
                + Regles.chiffresNational(champTelephone.getText().toString(), paysChoisi);

        bouton.setEnabled(false);
        bouton.setText(T.t("Création…"));

        Modeles.RegisterRequest requete = new Modeles.RegisterRequest(
                nom, prenom, email, motDePasse, telephone, dateIso);

        ApiClient.get(this).register(requete).enqueue(new Callback<Modeles.AuthResponse>() {
            @Override
            public void onResponse(Call<Modeles.AuthResponse> call, Response<Modeles.AuthResponse> r) {
                if (r.isSuccessful() && r.body() != null) {
                    new SessionManager(InscriptionActivity.this).ouvrir(r.body());
                    Ui.allerEspace(InscriptionActivity.this);
                } else {
                    reactiver();
                    montrerErreur(ErreurApi.message(r));
                }
            }

            @Override
            public void onFailure(Call<Modeles.AuthResponse> call, Throwable t) {
                reactiver();
                montrerErreur(ErreurApi.reseau(t));
            }
        });
    }

    private void reactiver() {
        bouton.setEnabled(true);
        bouton.setText(T.t("Créer mon compte"));
    }

    /** Erreur venant du serveur (ex. email déjà utilisé). */
    private void montrerErreur(String message) {
        erreur.setText(message);
        erreur.setVisibility(View.VISIBLE);
    }
}