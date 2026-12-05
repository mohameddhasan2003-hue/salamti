package com.salamti.mobile;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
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

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/** Agenda d'un médecin vu par l'administrateur : créneaux libres et patients (lecture seule). */
public class AgendaAdminActivity extends AppCompatActivity {

    private TextView choixMedecin, dateAffichee, infos, message, vide;
    private final List<Modeles.MedecinResponse> medecins = new ArrayList<>();
    private Modeles.MedecinResponse choisi;
    private Calendar jour;
    private CreneauxAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_agenda_admin);
        Ui.margesSysteme(findViewById(R.id.entete), true, false);
        Ui.iconesStatut(this, true);

        ((TextView) findViewById(R.id.titre)).setText(T.t("Agenda d'un médecin"));
        ((TextView) findViewById(R.id.sousTitre)).setText(T.t("Créneaux libres et patients, en lecture seule."));
        Nav.admin(this, R.id.nav_agenda);
        findViewById(R.id.btnRetour).setOnClickListener(v -> finish());

        choixMedecin = findViewById(R.id.choixMedecin);
        dateAffichee = findViewById(R.id.dateAffichee);
        infos = findViewById(R.id.infos);
        message = findViewById(R.id.message);
        vide = findViewById(R.id.vide);
        jour = Format.aujourdhui();
        choixMedecin.setText(T.t("Choisir un médecin"));
        dateAffichee.setText(Format.dateLongue(Format.dateIso(jour)));
        choixMedecin.setOnClickListener(v -> ouvrirChoix());
        findViewById(R.id.jourPrecedent).setOnClickListener(v -> changerJour(-1));
        findViewById(R.id.jourSuivant).setOnClickListener(v -> changerJour(1));

        RecyclerView liste = findViewById(R.id.liste);
        liste.setLayoutManager(new LinearLayoutManager(this));
        adapter = new CreneauxAdapter();
        liste.setAdapter(adapter);

        chargerMedecins();
    }

    private void changerJour(int delta) {
        jour.add(Calendar.DAY_OF_MONTH, delta);
        charger();
    }

    private void chargerMedecins() {
        ApiClient.get(this).medecins(null, null).enqueue(new Callback<List<Modeles.MedecinResponse>>() {
            @Override
            public void onResponse(Call<List<Modeles.MedecinResponse>> call, Response<List<Modeles.MedecinResponse>> r) {
                if (r.isSuccessful() && r.body() != null) {
                    medecins.clear();
                    for (Modeles.MedecinResponse m : r.body()) if (m.actif) medecins.add(m);
                    if (medecins.isEmpty()) {
                        vide.setText(T.t("Aucun médecin actif."));
                        vide.setVisibility(View.VISIBLE);
                    } else if (choisi == null) {
                        choisir(medecins.get(0));
                    }
                } else {
                    afficher(ErreurApi.message(r));
                }
            }

            @Override
            public void onFailure(Call<List<Modeles.MedecinResponse>> call, Throwable t) {
                afficher(ErreurApi.reseau(t));
            }
        });
    }

    private void ouvrirChoix() {
        if (medecins.isEmpty()) return;
        String[] noms = new String[medecins.size()];
        for (int i = 0; i < noms.length; i++) {
            Modeles.MedecinResponse m = medecins.get(i);
            noms[i] = T.t("Dr") + " " + m.prenom + " " + m.nom + " · " + m.specialite;
        }
        new AlertDialog.Builder(this)
                .setTitle(T.t("Choisir un médecin"))
                .setItems(noms, (d, i) -> choisir(medecins.get(i)))
                .show();
    }

    private void choisir(Modeles.MedecinResponse m) {
        choisi = m;
        choixMedecin.setText(T.t("Dr") + " " + m.prenom + " " + m.nom + " · " + m.specialite);
        charger();
    }

    private void charger() {
        dateAffichee.setText(Format.dateLongue(Format.dateIso(jour)));
        message.setVisibility(View.GONE);
        if (choisi == null) return;
        ApiClient.get(this).agendaMedecin(choisi.id, Format.dateIso(jour)).enqueue(new Callback<Modeles.AgendaResponse>() {
            @Override
            public void onResponse(Call<Modeles.AgendaResponse> call, Response<Modeles.AgendaResponse> r) {
                if (r.isSuccessful() && r.body() != null) {
                    List<Modeles.Creneau> c = r.body().creneaux == null ? new ArrayList<>() : r.body().creneaux;
                    int libres = 0;
                    for (Modeles.Creneau x : c) if (x.libre) libres++;
                    adapter.remplacer(c);
                    infos.setText(T.f("%d min par consultation · %d créneaux libres sur %d",
                            r.body().dureeConsultation, libres, c.size()));
                    vide.setText(T.t("Ce médecin ne consulte pas ce jour-là."));
                    vide.setVisibility(c.isEmpty() ? View.VISIBLE : View.GONE);
                } else {
                    adapter.remplacer(new ArrayList<>());
                    vide.setVisibility(View.GONE);
                    infos.setText("");
                    afficher(ErreurApi.message(r));
                }
            }

            @Override
            public void onFailure(Call<Modeles.AgendaResponse> call, Throwable t) {
                afficher(ErreurApi.reseau(t));
            }
        });
    }

    private void afficher(String texte) {
        message.setText(texte);
        message.setTextColor(ContextCompat.getColor(this, R.color.rouge));
        message.setVisibility(View.VISIBLE);
    }

    /** Liste des créneaux d'une journée : heure, patient et état (libre / réservé). */
    private static class CreneauxAdapter extends RecyclerView.Adapter<CreneauxAdapter.Vh> {
        private final List<Modeles.Creneau> liste = new ArrayList<>();

        void remplacer(List<Modeles.Creneau> nouvelle) {
            liste.clear();
            liste.addAll(nouvelle);
            notifyDataSetChanged();
        }

        @NonNull
        @Override
        public Vh onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            return new Vh(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_agenda, parent, false));
        }

        @Override
        public void onBindViewHolder(@NonNull Vh h, int position) {
            Modeles.Creneau c = liste.get(position);
            h.heure.setText(Format.heure(c.heureDebut));
            if (c.libre) {
                h.patient.setText(T.t("Créneau libre"));
                h.patient.setTextColor(ContextCompat.getColor(h.itemView.getContext(), R.color.gris));
                h.etat.setText(T.t("Libre"));
                h.etat.setBackgroundResource(R.drawable.fond_badge_vert);
                h.etat.setTextColor(ContextCompat.getColor(h.itemView.getContext(), R.color.vert));
            } else {
                h.patient.setText(c.patient == null ? "" : c.patient);
                h.patient.setTextColor(ContextCompat.getColor(h.itemView.getContext(), R.color.bleu_fonce));
                h.etat.setText(T.t("Réservé"));
                h.etat.setBackgroundResource(R.drawable.fond_badge);
                h.etat.setTextColor(ContextCompat.getColor(h.itemView.getContext(), R.color.bleu));
            }
        }

        @Override
        public int getItemCount() {
            return liste.size();
        }

        static class Vh extends RecyclerView.ViewHolder {
            final TextView heure, patient, etat;

            Vh(View v) {
                super(v);
                heure = v.findViewById(R.id.heure);
                patient = v.findViewById(R.id.patient);
                etat = v.findViewById(R.id.etat);
            }
        }
    }
}
