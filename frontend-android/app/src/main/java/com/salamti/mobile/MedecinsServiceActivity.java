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
import com.salamti.mobile.util.Format;
import com.salamti.mobile.util.Nav;
import com.salamti.mobile.util.T;
import com.salamti.mobile.util.Ui;

import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/** Médecins en service aujourd'hui (lecture seule) : qui reçoit, qui est disponible, charge du jour. */
public class MedecinsServiceActivity extends AppCompatActivity {

    private TextView message, vide, sousTitre;
    private MedecinServiceAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_medecins_service);
        Ui.margesSysteme(findViewById(R.id.entete), true, false);
        Ui.iconesStatut(this, true);

        ((TextView) findViewById(R.id.titre)).setText(T.t("Médecins en service"));
        sousTitre = findViewById(R.id.sousTitre);
        sousTitre.setText(Format.dateLongue(Format.dateIso(Format.aujourdhui())));
        Nav.admin(this, R.id.nav_accueil);
        findViewById(R.id.btnRetour).setOnClickListener(v -> finish());

        message = findViewById(R.id.message);
        vide = findViewById(R.id.vide);
        vide.setText(T.t("Aucun médecin n'a d'horaires aujourd'hui."));

        RecyclerView liste = findViewById(R.id.liste);
        liste.setLayoutManager(new LinearLayoutManager(this));
        adapter = new MedecinServiceAdapter();
        liste.setAdapter(adapter);
    }

    @Override
    protected void onResume() {
        super.onResume();
        ApiClient.get(this).medecinsEnService().enqueue(new Callback<List<Modeles.MedecinService>>() {
            @Override
            public void onResponse(Call<List<Modeles.MedecinService>> call, Response<List<Modeles.MedecinService>> r) {
                if (r.isSuccessful() && r.body() != null) {
                    adapter.remplacer(r.body());
                    int enConsultation = 0;
                    for (Modeles.MedecinService m : r.body()) {
                        if ("EN_CONSULTATION".equals(m.statut)) enConsultation++;
                    }
                    sousTitre.setText(Format.dateLongue(Format.dateIso(Format.aujourdhui())) + " · "
                            + T.f("%d en service, %d en consultation", r.body().size(), enConsultation));
                    vide.setVisibility(r.body().isEmpty() ? View.VISIBLE : View.GONE);
                } else {
                    afficher(ErreurApi.message(r));
                }
            }

            @Override
            public void onFailure(Call<List<Modeles.MedecinService>> call, Throwable t) {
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
