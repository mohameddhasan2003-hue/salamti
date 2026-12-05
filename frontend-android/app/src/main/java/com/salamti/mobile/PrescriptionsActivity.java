package com.salamti.mobile;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.salamti.mobile.api.ApiClient;
import com.salamti.mobile.api.ErreurApi;
import com.salamti.mobile.api.Modeles;
import com.salamti.mobile.util.T;
import com.salamti.mobile.util.Ui;

import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/** Mes prescriptions (patient) : les plus récentes en premier. */
public class PrescriptionsActivity extends AppCompatActivity {

    private TextView message, vide;
    private PrescriptionAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_prescriptions);
        Ui.margesSysteme(findViewById(R.id.entete), true, false);
        Ui.margesSysteme(findViewById(R.id.corps), false, true);
        Ui.iconesStatut(this, true);

        ((TextView) findViewById(R.id.titre)).setText(T.t("Mes prescriptions"));
        ((TextView) findViewById(R.id.sousTitre)).setText(T.t("Les traitements prescrits par vos médecins."));
        findViewById(R.id.btnRetour).setOnClickListener(v -> finish());
        message = findViewById(R.id.message);
        vide = findViewById(R.id.vide);
        vide.setText(T.t("Aucune prescription pour le moment."));

        RecyclerView liste = findViewById(R.id.liste);
        liste.setLayoutManager(new LinearLayoutManager(this));
        adapter = new PrescriptionAdapter();
        liste.setAdapter(adapter);

        ApiClient.get(this).mesPrescriptions().enqueue(new Callback<List<Modeles.PrescriptionResponse>>() {
            @Override
            public void onResponse(Call<List<Modeles.PrescriptionResponse>> call,
                                   Response<List<Modeles.PrescriptionResponse>> r) {
                if (r.isSuccessful() && r.body() != null) {
                    adapter.remplacer(r.body());
                    vide.setVisibility(r.body().isEmpty() ? View.VISIBLE : View.GONE);
                } else {
                    afficher(ErreurApi.message(r));
                }
            }

            @Override
            public void onFailure(Call<List<Modeles.PrescriptionResponse>> call, Throwable t) {
                afficher(ErreurApi.reseau(t));
            }
        });
    }

    private void afficher(String texte) {
        message.setText(texte);
        message.setTextColor(ContextCompat.getColor(this, R.color.rouge));
        message.setVisibility(View.VISIBLE);
    }
}
