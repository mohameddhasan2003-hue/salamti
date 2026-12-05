package com.salamti.mobile;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.salamti.mobile.api.ApiClient;
import com.salamti.mobile.api.ApiService;
import com.salamti.mobile.api.ErreurApi;
import com.salamti.mobile.api.Modeles;
import com.salamti.mobile.util.Format;
import com.salamti.mobile.util.Nav;
import com.salamti.mobile.util.T;
import com.salamti.mobile.util.Ui;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/** Mes rendez-vous : onglet « À venir » (avec annulation) et onglet « Passés ». */
public class MesRendezVousActivity extends AppCompatActivity {

    private TextView message, vide, ongletAVenir, ongletPasses;
    private RendezVousAdapter adapter;
    private Modeles.MesRendezVous donnees;
    private boolean surAVenir = true;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_mes_rendez_vous);
        Ui.margesSysteme(findViewById(R.id.entete), true, false);
        Ui.iconesStatut(this, true);

        ((TextView) findViewById(R.id.titre)).setText(T.t("Mes rendez-vous"));
        ((TextView) findViewById(R.id.sousTitre)).setText(T.t("Consultez, annulez et suivez vos consultations."));
        Nav.patient(this, R.id.nav_rdv);
        message = findViewById(R.id.message);
        vide = findViewById(R.id.vide);
        ongletAVenir = findViewById(R.id.ongletAVenir);
        ongletPasses = findViewById(R.id.ongletPasses);
        majOnglets();

        findViewById(R.id.btnRetour).setOnClickListener(v -> finish());
        ongletAVenir.setOnClickListener(v -> choisirOnglet(true));
        ongletPasses.setOnClickListener(v -> choisirOnglet(false));

        RecyclerView liste = findViewById(R.id.liste);
        liste.setLayoutManager(new LinearLayoutManager(this));
        adapter = new RendezVousAdapter(this::confirmerAnnulation);
        liste.setAdapter(adapter);

        charger();
    }

    private ApiService api() {
        return ApiClient.get(this);
    }

    private void choisirOnglet(boolean aVenir) {
        surAVenir = aVenir;
        majOnglets();
        afficherListe();
    }

    private void majOnglets() {
        int nbAVenir = donnees == null || donnees.aVenir == null ? 0 : donnees.aVenir.size();
        int nbPasses = donnees == null || donnees.passes == null ? 0 : donnees.passes.size();
        ongletAVenir.setText(T.t("À venir") + " (" + nbAVenir + ")");
        ongletPasses.setText(T.t("Passés") + " (" + nbPasses + ")");
        styler(ongletAVenir, surAVenir);
        styler(ongletPasses, !surAVenir);
    }

    private void styler(TextView onglet, boolean actif) {
        if (actif) {
            onglet.setBackgroundResource(R.drawable.fond_chip_actif);
        } else {
            onglet.setBackground(null);   // l'onglet inactif se fond dans la barre grise
        }
        onglet.setTextColor(ContextCompat.getColor(this, actif ? R.color.white : R.color.bleu_fonce));
    }

    // ---------- Chargement ----------
    private void charger() {
        api().mesRendezVous().enqueue(new Callback<Modeles.MesRendezVous>() {
            @Override
            public void onResponse(Call<Modeles.MesRendezVous> call, Response<Modeles.MesRendezVous> r) {
                if (r.isSuccessful() && r.body() != null) {
                    donnees = r.body();
                    majOnglets();
                    afficherListe();
                } else {
                    afficher(ErreurApi.message(r), false);
                }
            }

            @Override
            public void onFailure(Call<Modeles.MesRendezVous> call, Throwable t) {
                afficher(ErreurApi.reseau(t), false);
            }
        });
    }

    private void afficherListe() {
        if (donnees == null) return;
        java.util.List<Modeles.RendezVous> liste = surAVenir ? donnees.aVenir : donnees.passes;
        adapter.remplacer(liste, surAVenir);
        boolean aucun = liste == null || liste.isEmpty();
        vide.setText(T.t(surAVenir ? "Aucun rendez-vous à venir." : "Aucun rendez-vous passé."));
        vide.setVisibility(aucun ? View.VISIBLE : View.GONE);
    }

    // ---------- Annulation ----------
    private void confirmerAnnulation(final Modeles.RendezVous r) {
        new AlertDialog.Builder(this)
                .setTitle(T.t("Annuler le rendez-vous"))
                .setMessage(T.t("Dr") + " " + r.medecin + "\n"
                        + Format.dateLongue(r.date) + " · " + Format.heure(r.heureDebut)
                        + "\n\n" + T.t("Le créneau sera libéré et votre ticket supprimé de la file."))
                .setNegativeButton(T.t("Non"), null)
                .setPositiveButton(T.t("Oui, annuler"), (d, w) -> annuler(r))
                .show();
    }

    private void annuler(Modeles.RendezVous r) {
        api().annulerRendezVous(r.id).enqueue(new Callback<Modeles.RendezVous>() {
            @Override
            public void onResponse(Call<Modeles.RendezVous> call, Response<Modeles.RendezVous> resp) {
                if (resp.isSuccessful()) {
                    afficher(T.t("Rendez-vous annulé"), true);
                } else {
                    afficher(ErreurApi.message(resp), false);
                }
                charger();
            }

            @Override
            public void onFailure(Call<Modeles.RendezVous> call, Throwable t) {
                afficher(ErreurApi.reseau(t), false);
            }
        });
    }

    private void afficher(String texte, boolean succes) {
        message.setText(texte);
        message.setTextColor(ContextCompat.getColor(this, succes ? R.color.bleu : R.color.rouge));
        message.setVisibility(View.VISIBLE);
    }
}
