package com.salamti.mobile;

import com.salamti.mobile.util.Langue;
import com.salamti.mobile.util.T;

import android.content.Intent;
import android.os.Bundle;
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
import com.salamti.mobile.util.Regles;
import com.salamti.mobile.util.SessionManager;
import com.salamti.mobile.util.Ui;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class ConnexionActivity extends AppCompatActivity {

    private EditText champEmail;
    private EditText champMotDePasse;
    private TextView erreur;
    private MaterialButton bouton;
    private Champ[] champs;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_connexion);
        Ui.margesSysteme(findViewById(R.id.racine), true, true);
        Langue.brancher(this, findViewById(R.id.langue));

        champEmail = findViewById(R.id.champEmail);
        champMotDePasse = findViewById(R.id.champMotDePasse);
        erreur = findViewById(R.id.erreur);
        bouton = findViewById(R.id.btnValider);

        champs = new Champ[]{
                new Champ(champEmail, champEmail, (TextView) findViewById(R.id.erreurEmail),
                        Regles::email),
                new Champ(champMotDePasse, findViewById(R.id.boiteMotDePasse),
                        (TextView) findViewById(R.id.erreurMotDePasse),
                        t -> Regles.requis(t, T.t("Le mot de passe est obligatoire.")))
        };

        Ui.brancherOeil(champMotDePasse, (ImageView) findViewById(R.id.oeil));

        findViewById(R.id.btnRetour).setOnClickListener(v -> finish());
        findViewById(R.id.lienCreer).setOnClickListener(v -> {
            startActivity(new Intent(this, InscriptionActivity.class));
            finish();
        });
        findViewById(R.id.lienOublie).setOnClickListener(v ->
                startActivity(new Intent(this, OubliActivity.class)));

        bouton.setOnClickListener(v -> seConnecter());
    }

    private void seConnecter() {
        erreur.setVisibility(View.GONE);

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

        String email = champEmail.getText().toString().trim();
        String motDePasse = champMotDePasse.getText().toString();

        bouton.setEnabled(false);
        bouton.setText(T.t("Connexion…"));

        ApiClient.get(this).login(new Modeles.LoginRequest(email, motDePasse))
                .enqueue(new Callback<Modeles.AuthResponse>() {
                    @Override
                    public void onResponse(Call<Modeles.AuthResponse> call, Response<Modeles.AuthResponse> r) {
                        if (r.isSuccessful() && r.body() != null) {
                            new SessionManager(ConnexionActivity.this).ouvrir(r.body());
                            Ui.allerEspace(ConnexionActivity.this);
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
        bouton.setText(T.t("Se connecter"));
    }

    /** Erreur venant du serveur (ex. identifiants incorrects). */
    private void montrerErreur(String message) {
        erreur.setText(message);
        erreur.setVisibility(View.VISIBLE);
    }
}