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
import com.salamti.mobile.util.T;
import com.salamti.mobile.util.Ui;

import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/** Mes factures (patient) : payées et non payées, la plus récente en premier. */
public class FacturesActivity extends AppCompatActivity {

    private TextView message, vide, resume;
    private FactureAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_factures);
        Ui.margesSysteme(findViewById(R.id.entete), true, false);
        Ui.margesSysteme(findViewById(R.id.corps), false, true);
        Ui.iconesStatut(this, true);

        ((TextView) findViewById(R.id.titre)).setText(T.t("Mes factures"));
        ((TextView) findViewById(R.id.sousTitre)).setText(T.t("Le paiement se fait à l'accueil de la clinique."));
        findViewById(R.id.btnRetour).setOnClickListener(v -> finish());
        message = findViewById(R.id.message);
        vide = findViewById(R.id.vide);
        resume = findViewById(R.id.resume);
        vide.setText(T.t("Aucune facture pour le moment."));

        RecyclerView liste = findViewById(R.id.liste);
        liste.setLayoutManager(new LinearLayoutManager(this));
        adapter = new FactureAdapter(false, null);
        liste.setAdapter(adapter);
    }

    @Override
    protected void onResume() {
        super.onResume();
        ApiClient.get(this).mesFactures().enqueue(new Callback<List<Modeles.Facture>>() {
            @Override
            public void onResponse(Call<List<Modeles.Facture>> call, Response<List<Modeles.Facture>> r) {
                if (r.isSuccessful() && r.body() != null) {
                    adapter.remplacer(r.body());
                    vide.setVisibility(r.body().isEmpty() ? View.VISIBLE : View.GONE);
                    double reste = 0;
                    int n = 0;
                    for (Modeles.Facture f : r.body()) {
                        if (!"PAYEE".equals(f.statut)) {
                            reste += f.total;
                            n++;
                        }
                    }
                    resume.setVisibility(r.body().isEmpty() ? View.GONE : View.VISIBLE);
                    resume.setText(n == 0 ? T.t("Toutes vos factures sont payées.")
                            : T.t("Reste à payer : ") + Format.montant(reste));
                } else {
                    afficher(ErreurApi.message(r));
                }
            }

            @Override
            public void onFailure(Call<List<Modeles.Facture>> call, Throwable t) {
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
