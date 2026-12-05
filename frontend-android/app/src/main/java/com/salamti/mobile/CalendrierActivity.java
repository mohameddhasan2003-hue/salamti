package com.salamti.mobile;

import android.app.TimePickerDialog;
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

import com.google.android.material.button.MaterialButton;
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
import java.util.Locale;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/** Calendrier du médecin : il choisit un jour et saisit lui-même ses créneaux (heure de début et de fin). */
public class CalendrierActivity extends AppCompatActivity {

    private Calendar jour;
    private String heureDebut = "09:00", heureFin = "09:30";
    private TextView dateAffichee, infos, vide, message, debut, fin;
    private MaterialButton btnAjouter;
    private CreneauxAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_calendrier);
        Ui.margesSysteme(findViewById(R.id.entete), true, false);
        Ui.iconesStatut(this, true);

        ((TextView) findViewById(R.id.titre)).setText(T.t("Mon calendrier"));
        ((TextView) findViewById(R.id.sousTitre)).setText(T.t("Vous saisissez vous-même vos heures de consultation."));
        Nav.medecin(this, R.id.nav_calendrier);
        findViewById(R.id.btnRetour).setOnClickListener(v -> finish());

        ((TextView) findViewById(R.id.titreJour)).setText(T.t("Créneaux du jour"));
        ((TextView) findViewById(R.id.titreAjout)).setText(T.t("Ajouter un créneau"));
        ((TextView) findViewById(R.id.libDebut)).setText(T.t("Début"));
        ((TextView) findViewById(R.id.libFin)).setText(T.t("Fin"));
        dateAffichee = findViewById(R.id.dateAffichee);
        infos = findViewById(R.id.infos);
        vide = findViewById(R.id.vide);
        message = findViewById(R.id.message);
        debut = findViewById(R.id.debut);
        fin = findViewById(R.id.fin);
        btnAjouter = findViewById(R.id.btnAjouter);
        btnAjouter.setText(T.t("Ajouter le créneau"));

        jour = Format.aujourdhui();
        majHeures();
        debut.setOnClickListener(v -> choisirHeure(true));
        fin.setOnClickListener(v -> choisirHeure(false));
        btnAjouter.setOnClickListener(v -> ajouter());
        findViewById(R.id.jourPrecedent).setOnClickListener(v -> changerJour(-1));
        findViewById(R.id.jourSuivant).setOnClickListener(v -> changerJour(1));

        RecyclerView liste = findViewById(R.id.liste);
        liste.setLayoutManager(new LinearLayoutManager(this));
        adapter = new CreneauxAdapter(this::confirmerSuppression);
        liste.setAdapter(adapter);

        charger();
    }

    private void changerJour(int delta) {
        jour.add(Calendar.DAY_OF_MONTH, delta);
        charger();
    }

    private void majHeures() {
        debut.setText(heureDebut);
        fin.setText(heureFin);
    }

    private int enMinutes(String hhmm) {
        return Integer.parseInt(hhmm.substring(0, 2)) * 60 + Integer.parseInt(hhmm.substring(3, 5));
    }

    private String enTexte(int minutes) {
        minutes = Math.max(0, Math.min(minutes, 23 * 60 + 59));
        return String.format(Locale.US, "%02d:%02d", minutes / 60, minutes % 60);
    }

    private void choisirHeure(boolean pourDebut) {
        String actuelle = pourDebut ? heureDebut : heureFin;
        new TimePickerDialog(this, (vue, h, m) -> {
            String nouvelle = String.format(Locale.US, "%02d:%02d", h, m);
            if (pourDebut) {
                heureDebut = nouvelle;
                if (enMinutes(heureFin) <= enMinutes(heureDebut)) {
                    heureFin = enTexte(enMinutes(heureDebut) + 30);
                }
            } else {
                heureFin = nouvelle;
            }
            majHeures();
        }, Integer.parseInt(actuelle.substring(0, 2)), Integer.parseInt(actuelle.substring(3, 5)), true).show();
    }

    // ---------- Chargement ----------
    private void charger() {
        dateAffichee.setText(Format.dateLongue(Format.dateIso(jour)));
        message.setVisibility(View.GONE);
        ApiClient.get(this).mesCreneaux(Format.dateIso(jour)).enqueue(new Callback<List<Modeles.Creneau>>() {
            @Override
            public void onResponse(Call<List<Modeles.Creneau>> call, Response<List<Modeles.Creneau>> r) {
                if (r.isSuccessful() && r.body() != null) {
                    montrer(r.body());
                } else {
                    afficher(ErreurApi.message(r), false);
                }
            }

            @Override
            public void onFailure(Call<List<Modeles.Creneau>> call, Throwable t) {
                afficher(ErreurApi.reseau(t), false);
            }
        });
    }

    private void montrer(List<Modeles.Creneau> creneaux) {
        adapter.remplacer(creneaux);
        int libres = 0;
        for (Modeles.Creneau c : creneaux) if (c.libre) libres++;
        infos.setText(creneaux.isEmpty() ? "" : T.f("%d créneaux · %d libres", creneaux.size(), libres));
        vide.setText(T.t("Aucun créneau ce jour-là. Ajoutez vos heures ci-dessous."));
        vide.setVisibility(creneaux.isEmpty() ? View.VISIBLE : View.GONE);
    }

    // ---------- Ajout ----------
    private void ajouter() {
        if (enMinutes(heureDebut) >= enMinutes(heureFin)) {
            afficher(T.t("L'heure de fin doit être après l'heure de début"), false);
            return;
        }
        btnAjouter.setEnabled(false);
        Modeles.CreneauSaisiRequest requete =
                new Modeles.CreneauSaisiRequest(Format.dateIso(jour), heureDebut + ":00", heureFin + ":00");
        ApiClient.get(this).ajouterCreneau(requete).enqueue(new Callback<List<Modeles.Creneau>>() {
            @Override
            public void onResponse(Call<List<Modeles.Creneau>> call, Response<List<Modeles.Creneau>> r) {
                btnAjouter.setEnabled(true);
                if (r.isSuccessful() && r.body() != null) {
                    montrer(r.body());
                    afficher(T.t("Créneau ajouté."), true);
                } else {
                    afficher(ErreurApi.message(r), false);
                }
            }

            @Override
            public void onFailure(Call<List<Modeles.Creneau>> call, Throwable t) {
                btnAjouter.setEnabled(true);
                afficher(ErreurApi.reseau(t), false);
            }
        });
    }

    // ---------- Suppression ----------
    private void confirmerSuppression(Modeles.Creneau c) {
        new AlertDialog.Builder(this)
                .setTitle(T.t("Supprimer ce créneau ?"))
                .setMessage(Format.heure(c.heureDebut) + " – " + Format.heure(c.heureFin))
                .setNegativeButton(T.t("Annuler"), null)
                .setPositiveButton(T.t("Supprimer"), (d, i) -> supprimer(c))
                .show();
    }

    private void supprimer(Modeles.Creneau c) {
        if (c.id == null) return;
        ApiClient.get(this).supprimerCreneau(c.id).enqueue(new Callback<List<Modeles.Creneau>>() {
            @Override
            public void onResponse(Call<List<Modeles.Creneau>> call, Response<List<Modeles.Creneau>> r) {
                if (r.isSuccessful() && r.body() != null) {
                    montrer(r.body());
                    afficher(T.t("Créneau supprimé."), true);
                } else {
                    afficher(ErreurApi.message(r), false);
                }
            }

            @Override
            public void onFailure(Call<List<Modeles.Creneau>> call, Throwable t) {
                afficher(ErreurApi.reseau(t), false);
            }
        });
    }

    private void afficher(String texte, boolean succes) {
        message.setText(texte);
        message.setTextColor(ContextCompat.getColor(this, succes ? R.color.bleu : R.color.rouge));
        message.setVisibility(View.VISIBLE);
    }

    /** Liste des créneaux saisis : heures, patient éventuel, état et bouton supprimer. */
    private static class CreneauxAdapter extends RecyclerView.Adapter<CreneauxAdapter.Vh> {
        interface Ecouteur {
            void surSupprimer(Modeles.Creneau c);
        }

        private final List<Modeles.Creneau> liste = new ArrayList<>();
        private final Ecouteur ecouteur;

        CreneauxAdapter(Ecouteur ecouteur) {
            this.ecouteur = ecouteur;
        }

        void remplacer(List<Modeles.Creneau> nouvelle) {
            liste.clear();
            liste.addAll(nouvelle);
            notifyDataSetChanged();
        }

        @NonNull
        @Override
        public Vh onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            return new Vh(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_creneau_medecin, parent, false));
        }

        @Override
        public void onBindViewHolder(@NonNull Vh h, int position) {
            Modeles.Creneau c = liste.get(position);
            android.content.Context ctx = h.itemView.getContext();
            h.heures.setText(Format.heure(c.heureDebut) + " – " + Format.heure(c.heureFin));
            if (c.libre) {
                h.patient.setText(T.t("Créneau libre"));
                h.etat.setText(T.t("Libre"));
                h.etat.setBackgroundResource(R.drawable.fond_badge_vert);
                h.etat.setTextColor(ContextCompat.getColor(ctx, R.color.vert));
                h.supprimer.setVisibility(View.VISIBLE);
                h.supprimer.setOnClickListener(v -> ecouteur.surSupprimer(c));
            } else {
                h.patient.setText(c.patient == null ? "" : c.patient);
                h.etat.setText(T.t("Réservé"));
                h.etat.setBackgroundResource(R.drawable.fond_badge);
                h.etat.setTextColor(ContextCompat.getColor(ctx, R.color.bleu));
                h.supprimer.setVisibility(View.GONE);
                h.supprimer.setOnClickListener(null);
            }
        }

        @Override
        public int getItemCount() {
            return liste.size();
        }

        static class Vh extends RecyclerView.ViewHolder {
            final TextView heures, patient, etat, supprimer;

            Vh(View v) {
                super(v);
                heures = v.findViewById(R.id.heures);
                patient = v.findViewById(R.id.patient);
                etat = v.findViewById(R.id.etat);
                supprimer = v.findViewById(R.id.supprimer);
            }
        }
    }
}
