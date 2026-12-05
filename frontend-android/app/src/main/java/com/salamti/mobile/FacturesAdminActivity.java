package com.salamti.mobile;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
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

/** Factures du jour (administrateur) : filtres Tout / Payé / Impayé, recherche et enregistrement du paiement. */
public class FacturesAdminActivity extends AppCompatActivity {

    public static final String EXTRA_FILTRE = "filtre";

    private TextView message, vide, resume, dateAffichee, filtreTout, filtrePaye, filtreImpaye;
    private EditText recherche;
    private FactureAdapter adapter;
    private Calendar jour;
    private String filtre = "TOUT";
    private final Handler handler = new Handler(Looper.getMainLooper());
    private Runnable rechercheEnAttente;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_factures_admin);
        Ui.margesSysteme(findViewById(R.id.entete), true, false);
        Ui.iconesStatut(this, true);

        ((TextView) findViewById(R.id.titre)).setText(T.t("Factures"));
        ((TextView) findViewById(R.id.sousTitre)).setText(T.t("Factures du jour et paiements."));
        Nav.admin(this, R.id.nav_factures);
        findViewById(R.id.btnRetour).setOnClickListener(v -> finish());

        message = findViewById(R.id.message);
        vide = findViewById(R.id.vide);
        resume = findViewById(R.id.resume);
        dateAffichee = findViewById(R.id.dateAffichee);
        filtreTout = findViewById(R.id.filtreTout);
        filtrePaye = findViewById(R.id.filtrePaye);
        filtreImpaye = findViewById(R.id.filtreImpaye);
        recherche = findViewById(R.id.recherche);
        jour = Format.aujourdhui();
        String initial = getIntent().getStringExtra(EXTRA_FILTRE);
        if (initial != null) filtre = initial;

        filtreTout.setText(T.t("Tout"));
        filtrePaye.setText(T.t("Payé"));
        filtreImpaye.setText(T.t("Impayé"));
        filtreTout.setOnClickListener(v -> choisir("TOUT"));
        filtrePaye.setOnClickListener(v -> choisir("PAYEE"));
        filtreImpaye.setOnClickListener(v -> choisir("NON_PAYEE"));
        majFiltres();

        recherche.setHint(T.t("Rechercher (numéro, patient, médecin)"));
        recherche.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {
            }

            @Override
            public void onTextChanged(CharSequence s, int a, int b, int c) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                if (rechercheEnAttente != null) handler.removeCallbacks(rechercheEnAttente);
                rechercheEnAttente = FacturesAdminActivity.this::charger;
                handler.postDelayed(rechercheEnAttente, 400);
            }
        });

        findViewById(R.id.jourPrecedent).setOnClickListener(v -> changerJour(-1));
        findViewById(R.id.jourSuivant).setOnClickListener(v -> changerJour(1));

        RecyclerView liste = findViewById(R.id.liste);
        liste.setLayoutManager(new LinearLayoutManager(this));
        adapter = new FactureAdapter(true, this::confirmerPaiement);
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
        styler(filtrePaye, "PAYEE".equals(filtre));
        styler(filtreImpaye, "NON_PAYEE".equals(filtre));
    }

    private void styler(TextView v, boolean actif) {
        if (actif) v.setBackgroundResource(R.drawable.fond_chip_actif); else v.setBackground(null);
        v.setTextColor(ContextCompat.getColor(this, actif ? R.color.white : R.color.bleu_fonce));
    }

    private void charger() {
        message.setVisibility(View.GONE);
        dateAffichee.setText(Format.dateLongue(Format.dateIso(jour)));
        String q = recherche.getText().toString().trim();
        ApiClient.get(this).facturesAdmin(filtre, Format.dateIso(jour), q.isEmpty() ? null : q)
                .enqueue(new Callback<List<Modeles.Facture>>() {
                    @Override
                    public void onResponse(Call<List<Modeles.Facture>> call, Response<List<Modeles.Facture>> r) {
                        if (r.isSuccessful() && r.body() != null) {
                            adapter.remplacer(r.body());
                            vide.setText(T.t("Aucune facture pour ce jour."));
                            vide.setVisibility(r.body().isEmpty() ? View.VISIBLE : View.GONE);
                            majResume(r.body());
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

    private void majResume(List<Modeles.Facture> factures) {
        if (factures.isEmpty()) {
            resume.setVisibility(View.GONE);
            return;
        }
        double paye = 0, impaye = 0;
        for (Modeles.Facture f : factures) {
            if ("PAYEE".equals(f.statut)) paye += f.total; else impaye += f.total;
        }
        resume.setText(T.f("%d factures", factures.size()) + "\n" + T.t("Encaissé : ") + Format.montant(paye)
                + "\n" + T.t("Reste à encaisser : ") + Format.montant(impaye));
        resume.setVisibility(View.VISIBLE);
    }

    private void confirmerPaiement(Modeles.Facture f) {
        new AlertDialog.Builder(this)
                .setTitle(T.t("Enregistrer le paiement"))
                .setMessage(T.f("Confirmer le paiement de %s pour la facture %s (%s) ?",
                        Format.montant(f.total), f.numero, f.patient))
                .setNegativeButton(T.t("Annuler"), null)
                .setPositiveButton(T.t("Confirmer"), (d, w) -> payer(f))
                .show();
    }

    private void payer(Modeles.Facture f) {
        ApiClient.get(this).payerFacture(f.id).enqueue(new Callback<Modeles.Facture>() {
            @Override
            public void onResponse(Call<Modeles.Facture> call, Response<Modeles.Facture> r) {
                if (r.isSuccessful()) {
                    charger();
                } else {
                    afficher(ErreurApi.message(r));
                    charger();
                }
            }

            @Override
            public void onFailure(Call<Modeles.Facture> call, Throwable t) {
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
