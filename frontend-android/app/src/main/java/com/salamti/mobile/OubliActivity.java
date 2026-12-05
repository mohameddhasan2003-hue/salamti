package com.salamti.mobile;

import com.salamti.mobile.util.T;

import android.content.Intent;
import android.os.Bundle;
import android.util.Patterns;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;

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

public class OubliActivity extends AppCompatActivity {

    private EditText champEmail;
    private TextView message;
    private MaterialButton bouton;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_oubli);
        Ui.margesSysteme(findViewById(R.id.racine), true, true);

        champEmail = findViewById(R.id.champEmail);
        message = findViewById(R.id.message);
        bouton = findViewById(R.id.btnValider);

        findViewById(R.id.btnRetour).setOnClickListener(v -> finish());
        findViewById(R.id.lienCode).setOnClickListener(v ->
                startActivity(new Intent(this, ReinitialisationActivity.class)));
        bouton.setOnClickListener(v -> envoyer());
    }

    private void envoyer() {
        String email = champEmail.getText().toString().trim();
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            afficher(T.t("Saisissez une adresse email valide."), false);
            return;
        }

        message.setVisibility(View.GONE);
        bouton.setEnabled(false);
        bouton.setText(T.t("Envoi…"));

        ApiClient.get(this).motDePasseOublie(new Modeles.ForgotPasswordRequest(email))
                .enqueue(new Callback<Modeles.Message>() {
                    @Override
                    public void onResponse(Call<Modeles.Message> call, Response<Modeles.Message> r) {
                        reactiver();
                        if (r.isSuccessful() && r.body() != null) {
                            afficher(r.body().message, true);
                            startActivity(new Intent(OubliActivity.this, ReinitialisationActivity.class));
                        } else {
                            afficher(ErreurApi.message(r), false);
                        }
                    }

                    @Override
                    public void onFailure(Call<Modeles.Message> call, Throwable t) {
                        reactiver();
                        afficher(ErreurApi.reseau(t), false);
                    }
                });
    }

    private void reactiver() {
        bouton.setEnabled(true);
        bouton.setText(T.t("Envoyer le code"));
    }

    private void afficher(String texte, boolean succes) {
        message.setText(texte);
        message.setTextColor(ContextCompat.getColor(this, succes ? R.color.bleu : R.color.rouge));
        message.setVisibility(View.VISIBLE);
    }
}