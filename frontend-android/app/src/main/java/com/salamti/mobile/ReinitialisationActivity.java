package com.salamti.mobile;

import com.salamti.mobile.util.T;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.google.android.material.button.MaterialButton;
import com.salamti.mobile.api.ApiClient;
import com.salamti.mobile.api.ErreurApi;
import com.salamti.mobile.api.Modeles;
import com.salamti.mobile.util.Ui;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class ReinitialisationActivity extends AppCompatActivity {

    private EditText champJeton;
    private EditText champMotDePasse;
    private TextView message;
    private MaterialButton bouton;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_reinitialisation);
        Ui.margesSysteme(findViewById(R.id.racine), true, true);

        champJeton = findViewById(R.id.champJeton);
        champMotDePasse = findViewById(R.id.champMotDePasse);
        message = findViewById(R.id.message);
        bouton = findViewById(R.id.btnValider);

        Ui.brancherOeil(champMotDePasse, (ImageView) findViewById(R.id.oeil));
        findViewById(R.id.btnRetour).setOnClickListener(v -> finish());
        bouton.setOnClickListener(v -> reinitialiser());
    }

    private void reinitialiser() {
        String jeton = champJeton.getText().toString().trim();
        String motDePasse = champMotDePasse.getText().toString();

        if (jeton.isEmpty()) {
            afficher(T.t("Saisissez le code reçu."));
            return;
        }
        if (motDePasse.length() < 8) {
            afficher(T.t("Le mot de passe doit contenir au moins 8 caractères."));
            return;
        }

        message.setVisibility(View.GONE);
        bouton.setEnabled(false);
        bouton.setText(T.t("Réinitialisation…"));

        ApiClient.get(this).reinitialiser(new Modeles.ResetPasswordRequest(jeton, motDePasse))
                .enqueue(new Callback<Modeles.Message>() {
                    @Override
                    public void onResponse(Call<Modeles.Message> call, Response<Modeles.Message> r) {
                        if (r.isSuccessful()) {
                            Toast.makeText(ReinitialisationActivity.this,
                                    T.t("Mot de passe modifié. Connectez-vous."), Toast.LENGTH_LONG).show();
                            // Retour à l'accueil puis à la connexion.
                            Intent accueil = new Intent(ReinitialisationActivity.this, AccueilActivity.class);
                            accueil.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                            startActivity(accueil);
                            startActivity(new Intent(ReinitialisationActivity.this, ConnexionActivity.class));
                        } else {
                            reactiver();
                            afficher(ErreurApi.message(r));
                        }
                    }

                    @Override
                    public void onFailure(Call<Modeles.Message> call, Throwable t) {
                        reactiver();
                        afficher(ErreurApi.reseau(t));
                    }
                });
    }

    private void reactiver() {
        bouton.setEnabled(true);
        bouton.setText(T.t("Réinitialiser"));
    }

    private void afficher(String texte) {
        message.setText(texte);
        message.setTextColor(ContextCompat.getColor(this, R.color.rouge));
        message.setVisibility(View.VISIBLE);
    }
}