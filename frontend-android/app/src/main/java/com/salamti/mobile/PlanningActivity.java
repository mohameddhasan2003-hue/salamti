package com.salamti.mobile;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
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

import java.util.Calendar;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/** Planning du médecin : rendez-vous d'un jour, avec Démarrer / Terminer la consultation. */
public class PlanningActivity extends AppCompatActivity {

    private TextView dateAffichee, message, vide, sousTitre;
    private PlanningAdapter adapter;
    private Calendar jour;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_planning);
        Ui.margesSysteme(findViewById(R.id.entete), true, false);
        Ui.iconesStatut(this, true);

        ((TextView) findViewById(R.id.titre)).setText(T.t("Mon planning"));
        sousTitre = findViewById(R.id.sousTitre);
        Nav.medecin(this, R.id.nav_planning);
        findViewById(R.id.btnRetour).setOnClickListener(v -> finish());

        dateAffichee = findViewById(R.id.dateAffichee);
        message = findViewById(R.id.message);
        vide = findViewById(R.id.vide);
        jour = Format.aujourdhui();

        TextView btnAujourdhui = findViewById(R.id.btnAujourdhui);
        btnAujourdhui.setText(T.t("Aujourd'hui"));
        btnAujourdhui.setOnClickListener(v -> {
            jour = Format.aujourdhui();
            charger();
        });
        findViewById(R.id.jourPrecedent).setOnClickListener(v -> changerJour(-1));
        findViewById(R.id.jourSuivant).setOnClickListener(v -> changerJour(1));

        RecyclerView liste = findViewById(R.id.liste);
        liste.setLayoutManager(new LinearLayoutManager(this));
        adapter = new PlanningAdapter(new PlanningAdapter.Ecouteur() {
            @Override
            public void surDemarrer(Modeles.RendezVous r) {
                confirmer(T.f("Démarrer la consultation de %s ?", r.patient), () -> demarrer(r));
            }

            @Override
            public void surTerminer(Modeles.RendezVous r) {
                confirmer(T.f("Terminer la consultation de %s ?", r.patient), () -> terminer(r));
            }

            @Override
            public void surOuvrir(Modeles.RendezVous r) {
                Intent i = new Intent(PlanningActivity.this, ConsultationActivity.class);
                i.putExtra(ConsultationActivity.EXTRA_RDV, r.id == null ? 0L : r.id);
                i.putExtra(ConsultationActivity.EXTRA_PATIENT_ID, r.patientId == null ? 0L : r.patientId);
                i.putExtra(ConsultationActivity.EXTRA_NOM, r.patient);
                i.putExtra(ConsultationActivity.EXTRA_SAISIE,
                        "EN_COURS".equals(r.ticketStatut) || "TERMINE".equals(r.statut));
                startActivity(i);
            }
        });
        liste.setAdapter(adapter);

        charger();
    }

    private void changerJour(int delta) {
        jour.add(Calendar.DAY_OF_MONTH, delta);
        charger();
    }

    private boolean estAujourdhui() {
        return Format.dateIso(jour).equals(Format.dateIso(Format.aujourdhui()));
    }

    private void confirmer(String question, Runnable action) {
        new AlertDialog.Builder(this)
                .setMessage(question)
                .setPositiveButton(T.t("Oui"), (d, w) -> action.run())
                .setNegativeButton(T.t("Non"), null)
                .show();
    }

    // ---------- Chargement ----------
    private void charger() {
        message.setVisibility(View.GONE);
        dateAffichee.setText(Format.dateLongue(Format.dateIso(jour)));
        ApiClient.get(this).monPlanning(Format.dateIso(jour)).enqueue(new Callback<List<Modeles.RendezVous>>() {
            @Override
            public void onResponse(Call<List<Modeles.RendezVous>> call, Response<List<Modeles.RendezVous>> r) {
                if (r.isSuccessful() && r.body() != null) {
                    afficherListe(r.body());
                } else {
                    afficher(ErreurApi.message(r), false);
                }
            }

            @Override
            public void onFailure(Call<List<Modeles.RendezVous>> call, Throwable t) {
                afficher(ErreurApi.reseau(t), false);
            }
        });
    }

    private void afficherListe(List<Modeles.RendezVous> liste) {
        adapter.remplacer(liste, estAujourdhui());
        int actifs = 0;
        for (Modeles.RendezVous r : liste) if (!"ANNULE".equals(r.statut)) actifs++;
        sousTitre.setText(actifs == 0 ? T.t("Aucun rendez-vous ce jour-là.") : T.f("%d rendez-vous", actifs));
        vide.setText(T.t("Aucun rendez-vous ce jour-là."));
        vide.setVisibility(liste.isEmpty() ? View.VISIBLE : View.GONE);
    }

    // ---------- Actions ----------
    private void demarrer(Modeles.RendezVous r) {
        ApiClient.get(this).demarrer(r.id).enqueue(rappel(T.t("Consultation démarrée.")));
    }

    private void terminer(Modeles.RendezVous r) {
        ApiClient.get(this).terminer(r.id).enqueue(rappel(T.t("Consultation terminée.")));
    }

    private Callback<Modeles.RendezVous> rappel(final String succes) {
        return new Callback<Modeles.RendezVous>() {
            @Override
            public void onResponse(Call<Modeles.RendezVous> call, Response<Modeles.RendezVous> r) {
                if (r.isSuccessful()) {
                    charger();
                    afficher(succes, true);
                } else {
                    afficher(ErreurApi.message(r), false);
                }
            }

            @Override
            public void onFailure(Call<Modeles.RendezVous> call, Throwable t) {
                afficher(ErreurApi.reseau(t), false);
            }
        };
    }

    private void afficher(String texte, boolean succes) {
        message.setText(texte);
        message.setTextColor(ContextCompat.getColor(this, succes ? R.color.bleu : R.color.rouge));
        message.setVisibility(View.VISIBLE);
    }
}
