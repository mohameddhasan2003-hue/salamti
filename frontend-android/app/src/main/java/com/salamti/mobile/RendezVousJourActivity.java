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

import java.util.Calendar;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/** Rendez-vous du jour de toute la clinique : filtres Tout / À venir / Terminés / Annulés, jour par jour. */
public class RendezVousJourActivity extends AppCompatActivity {

    private TextView message, vide, sousTitre, dateAffichee, filtreTout, filtreConfirme, filtreTermine, filtreAnnule;
    private RdvJourAdapter adapter;
    private Calendar jour;
    private String filtre = "TOUT";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_rdv_jour);
        Ui.margesSysteme(findViewById(R.id.entete), true, false);
        Ui.iconesStatut(this, true);

        ((TextView) findViewById(R.id.titre)).setText(T.t("Rendez-vous du jour"));
        sousTitre = findViewById(R.id.sousTitre);
        Nav.admin(this, R.id.nav_accueil);
        findViewById(R.id.btnRetour).setOnClickListener(v -> finish());

        message = findViewById(R.id.message);
        vide = findViewById(R.id.vide);
        dateAffichee = findViewById(R.id.dateAffichee);
        filtreTout = findViewById(R.id.filtreTout);
        filtreConfirme = findViewById(R.id.filtreConfirme);
        filtreTermine = findViewById(R.id.filtreTermine);
        filtreAnnule = findViewById(R.id.filtreAnnule);
        jour = Format.aujourdhui();

        filtreTout.setText(T.t("Tout"));
        filtreConfirme.setText(T.t("À venir"));
        filtreTermine.setText(T.t("Terminés"));
        filtreAnnule.setText(T.t("Annulés"));
        filtreTout.setOnClickListener(v -> choisir("TOUT"));
        filtreConfirme.setOnClickListener(v -> choisir("CONFIRME"));
        filtreTermine.setOnClickListener(v -> choisir("TERMINE"));
        filtreAnnule.setOnClickListener(v -> choisir("ANNULE"));
        majFiltres();

        findViewById(R.id.jourPrecedent).setOnClickListener(v -> changerJour(-1));
        findViewById(R.id.jourSuivant).setOnClickListener(v -> changerJour(1));

        RecyclerView liste = findViewById(R.id.liste);
        liste.setLayoutManager(new LinearLayoutManager(this));
        adapter = new RdvJourAdapter();
        liste.setAdapter(adapter);
    }

    @Override
    protected void onResume() {
        super.onResume();
        charger();
    }

    private void choisir(String valeur) {
        filtre = valeur;
        majFiltres();
        charger();
    }

    private void changerJour(int delta) {
        jour.add(Calendar.DAY_OF_MONTH, delta);
        charger();
    }

    private void majFiltres() {
        styler(filtreTout, "TOUT".equals(filtre));
        styler(filtreConfirme, "CONFIRME".equals(filtre));
        styler(filtreTermine, "TERMINE".equals(filtre));
        styler(filtreAnnule, "ANNULE".equals(filtre));
    }

    private void styler(TextView v, boolean actif) {
        if (actif) v.setBackgroundResource(R.drawable.fond_chip_actif); else v.setBackground(null);
        v.setTextColor(ContextCompat.getColor(this, actif ? R.color.white : R.color.bleu_fonce));
    }

    private void charger() {
        message.setVisibility(View.GONE);
        dateAffichee.setText(Format.dateLongue(Format.dateIso(jour)));
        ApiClient.get(this).rendezVousAdmin(filtre, Format.dateIso(jour))
                .enqueue(new Callback<List<Modeles.RendezVous>>() {
                    @Override
                    public void onResponse(Call<List<Modeles.RendezVous>> call, Response<List<Modeles.RendezVous>> r) {
                        if (r.isSuccessful() && r.body() != null) {
                            adapter.remplacer(r.body());
                            sousTitre.setText(T.f("%d rendez-vous", r.body().size()));
                            vide.setText(T.t("Aucun rendez-vous pour ce jour."));
                            vide.setVisibility(r.body().isEmpty() ? View.VISIBLE : View.GONE);
                        } else {
                            afficher(ErreurApi.message(r));
                        }
                    }

                    @Override
                    public void onFailure(Call<List<Modeles.RendezVous>> call, Throwable t) {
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
