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

/** File d'attente (lecture seule) avec filtres Tout / En consultation / En attente. */
public class FileAdminActivity extends AppCompatActivity {

    private TextView message, vide, dateAffichee, filtreTout, filtreEnCours, filtreEnAttente;
    private TicketAdminAdapter adapter;
    private Calendar jour;
    private String filtre = "TOUT";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_file_admin);
        Ui.margesSysteme(findViewById(R.id.entete), true, false);
        Ui.iconesStatut(this, true);

        ((TextView) findViewById(R.id.titre)).setText(T.t("File d'attente"));
        ((TextView) findViewById(R.id.sousTitre)).setText(T.t("Suivi des patients, en lecture seule."));
        Nav.admin(this, R.id.nav_file);
        findViewById(R.id.btnRetour).setOnClickListener(v -> finish());

        message = findViewById(R.id.message);
        vide = findViewById(R.id.vide);
        dateAffichee = findViewById(R.id.dateAffichee);
        filtreTout = findViewById(R.id.filtreTout);
        filtreEnCours = findViewById(R.id.filtreEnCours);
        filtreEnAttente = findViewById(R.id.filtreEnAttente);
        jour = Format.aujourdhui();

        filtreTout.setText(T.t("Tout"));
        filtreEnCours.setText(T.t("En consultation"));
        filtreEnAttente.setText(T.t("En attente"));
        filtreTout.setOnClickListener(v -> choisir("TOUT"));
        filtreEnCours.setOnClickListener(v -> choisir("EN_COURS"));
        filtreEnAttente.setOnClickListener(v -> choisir("EN_ATTENTE"));
        majFiltres();

        findViewById(R.id.jourPrecedent).setOnClickListener(v -> changerJour(-1));
        findViewById(R.id.jourSuivant).setOnClickListener(v -> changerJour(1));

        RecyclerView liste = findViewById(R.id.liste);
        liste.setLayoutManager(new LinearLayoutManager(this));
        adapter = new TicketAdminAdapter();
        liste.setAdapter(adapter);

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
        styler(filtreEnCours, "EN_COURS".equals(filtre));
        styler(filtreEnAttente, "EN_ATTENTE".equals(filtre));
    }

    private void styler(TextView v, boolean actif) {
        if (actif) v.setBackgroundResource(R.drawable.fond_chip_actif); else v.setBackground(null);
        v.setTextColor(ContextCompat.getColor(this, actif ? R.color.white : R.color.bleu_fonce));
    }

    private void charger() {
        message.setVisibility(View.GONE);
        dateAffichee.setText(Format.dateLongue(Format.dateIso(jour)));
        ApiClient.get(this).fileAdmin(filtre, Format.dateIso(jour)).enqueue(new Callback<List<Modeles.Ticket>>() {
            @Override
            public void onResponse(Call<List<Modeles.Ticket>> call, Response<List<Modeles.Ticket>> r) {
                if (r.isSuccessful() && r.body() != null) {
                    adapter.remplacer(r.body());
                    vide.setText(T.t("Aucun patient dans la file."));
                    vide.setVisibility(r.body().isEmpty() ? View.VISIBLE : View.GONE);
                } else {
                    afficher(ErreurApi.message(r));
                }
            }

            @Override
            public void onFailure(Call<List<Modeles.Ticket>> call, Throwable t) {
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
