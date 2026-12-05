package com.salamti.mobile;

import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.GridLayoutManager;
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

import java.util.ArrayList;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * Prise de rendez-vous : spécialité, jour, médecin, créneau, confirmation.
 * Le serveur confirme tout de suite le rendez-vous si le créneau est libre et crée le ticket (RG1, RG2).
 */
public class ReservationActivity extends AppCompatActivity {

    private static final int NB_JOURS = 14;

    private TextView message, vide, dateChoisie;
    private HorizontalScrollView defilSpecialites, defilJours;
    private LinearLayout chipsSpecialites, chipsJours;
    private MedecinDispoAdapter adapter;

    private final List<TextView> puces = new ArrayList<>();       // puces des spécialités
    private final List<Long> idsSpecialites = new ArrayList<>();  // null = toutes
    private final List<TextView> pucesJours = new ArrayList<>();
    private final List<String> datesIso = new ArrayList<>();

    private Long specialiteId = null;
    private String dateIso;
    private int numeroRequete = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_reservation);
        Ui.margesSysteme(findViewById(R.id.entete), true, false);
        Ui.iconesStatut(this, true);

        ((TextView) findViewById(R.id.titre)).setText(T.t("Prendre un rendez-vous"));
        ((TextView) findViewById(R.id.sousTitre)).setText(T.t("Choisissez votre médecin en 3 étapes."));
        ((TextView) findViewById(R.id.lblSpecialite)).setText("1. " + T.t("Spécialité"));
        ((TextView) findViewById(R.id.lblJour)).setText("2. " + T.t("Jour"));
        ((TextView) findViewById(R.id.lblMedecin)).setText("3. " + T.t("Médecin disponible"));
        Nav.patient(this, R.id.nav_reserver);

        message = findViewById(R.id.message);
        vide = findViewById(R.id.vide);
        chipsSpecialites = findViewById(R.id.chipsSpecialites);
        chipsJours = findViewById(R.id.chipsJours);
        dateChoisie = findViewById(R.id.dateChoisie);
        defilSpecialites = findViewById(R.id.defilSpecialites);
        defilJours = findViewById(R.id.defilJours);

        findViewById(R.id.btnRetour).setOnClickListener(v -> finish());
        // Flèches : font défiler les listes d'un clic (en plus du glissement du doigt)
        findViewById(R.id.flecheSpecG).setOnClickListener(v -> defiler(defilSpecialites, -1));
        findViewById(R.id.flecheSpecD).setOnClickListener(v -> defiler(defilSpecialites, 1));
        findViewById(R.id.flecheJourG).setOnClickListener(v -> defiler(defilJours, -1));
        findViewById(R.id.flecheJourD).setOnClickListener(v -> defiler(defilJours, 1));

        RecyclerView liste = findViewById(R.id.liste);
        liste.setLayoutManager(new LinearLayoutManager(this));
        adapter = new MedecinDispoAdapter(this::ouvrirCreneaux);
        liste.setAdapter(adapter);

        construireJours();
        ajouterPuceSpecialite(T.t("Toutes les spécialités"), null);
        marquer(puces, 0);
        chargerSpecialites();
        chargerMedecins();
    }

    private ApiService api() {
        return ApiClient.get(this);
    }

    // ---------- Puces ----------
    private TextView creerPuce(String texte) {
        TextView p = new TextView(this);
        p.setText(texte);
        p.setGravity(Gravity.CENTER);
        p.setTextSize(14);
        p.setPadding(dp(14), dp(8), dp(14), dp(8));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMarginEnd(dp(8));
        p.setLayoutParams(lp);
        return p;
    }

    /** Met en couleur la puce choisie, les autres redeviennent blanches. */
    private void marquer(List<TextView> liste, int choisie) {
        for (int i = 0; i < liste.size(); i++) {
            TextView p = liste.get(i);
            boolean actif = i == choisie;
            p.setBackgroundResource(actif ? R.drawable.fond_chip_actif : R.drawable.fond_chip);
            p.setTextColor(ContextCompat.getColor(this, actif ? R.color.white : R.color.bleu_fonce));
        }
    }

    /** Fait défiler une liste horizontale d'environ deux puces vers la gauche (-1) ou la droite (1). */
    private void defiler(HorizontalScrollView liste, int sens) {
        liste.smoothScrollBy(sens * dp(180), 0);
    }

    private void majDateChoisie() {
        dateChoisie.setText(T.t("Jour choisi : ") + Format.dateLongue(dateIso));
    }

    private int dp(int valeur) {
        return Math.round(valeur * getResources().getDisplayMetrics().density);
    }

    // ---------- Spécialités ----------
    private void ajouterPuceSpecialite(String texte, Long id) {
        final int index = puces.size();
        TextView p = creerPuce(texte);
        p.setOnClickListener(v -> {
            specialiteId = idsSpecialites.get(index);
            marquer(puces, index);
            chargerMedecins();
        });
        puces.add(p);
        idsSpecialites.add(id);
        chipsSpecialites.addView(p);
    }

    private void chargerSpecialites() {
        api().specialitesPatient().enqueue(new Callback<List<Modeles.ReferentielResponse>>() {
            @Override
            public void onResponse(Call<List<Modeles.ReferentielResponse>> call,
                                   Response<List<Modeles.ReferentielResponse>> r) {
                if (r.isSuccessful() && r.body() != null) {
                    for (Modeles.ReferentielResponse s : r.body()) {
                        if (s.nbMedecins > 0) ajouterPuceSpecialite(s.nom, s.id);
                    }
                    // La puce choisie reste colorée même après l'ajout des autres.
                    int choisie = Math.max(0, idsSpecialites.indexOf(specialiteId));
                    marquer(puces, choisie);
                } else {
                    afficher(ErreurApi.message(r), false);
                }
            }

            @Override
            public void onFailure(Call<List<Modeles.ReferentielResponse>> call, Throwable t) {
                afficher(ErreurApi.reseau(t), false);
            }
        });
    }

    // ---------- Jours ----------
    private void construireJours() {
        for (int i = 0; i < NB_JOURS; i++) {
            java.util.Calendar c = Format.aujourdhui();
            c.add(java.util.Calendar.DAY_OF_MONTH, i);
            final String iso = Format.dateIso(c);
            final int index = i;
            String jour = i == 0 ? T.t("Aujourd'hui") : Format.jourCourt(c);
            TextView p = creerPuce(jour + "\n" + c.get(java.util.Calendar.DAY_OF_MONTH));
            p.setMinWidth(dp(64));
            p.setPadding(dp(12), dp(10), dp(12), dp(10));
            p.setTypeface(p.getTypeface(), android.graphics.Typeface.BOLD);
            p.setOnClickListener(v -> {
                dateIso = datesIso.get(index);
                marquer(pucesJours, index);
                majDateChoisie();
                chargerMedecins();
            });
            pucesJours.add(p);
            datesIso.add(iso);
            chipsJours.addView(p);
        }
        dateIso = datesIso.get(0);
        marquer(pucesJours, 0);
        majDateChoisie();
    }

    // ---------- Médecins disponibles ----------
    private void chargerMedecins() {
        message.setVisibility(View.GONE);
        vide.setVisibility(View.GONE);
        final int numero = ++numeroRequete;
        api().medecinsDisponibles(specialiteId, dateIso).enqueue(new Callback<List<Modeles.MedecinDisponible>>() {
            @Override
            public void onResponse(Call<List<Modeles.MedecinDisponible>> call,
                                   Response<List<Modeles.MedecinDisponible>> r) {
                if (numero != numeroRequete) return;   // une réponse plus récente est déjà arrivée
                if (r.isSuccessful() && r.body() != null) {
                    adapter.remplacer(r.body());
                    vide.setText(T.t("Aucun médecin disponible ce jour-là. Essayez un autre jour."));
                    vide.setVisibility(r.body().isEmpty() ? View.VISIBLE : View.GONE);
                } else {
                    adapter.remplacer(null);
                    afficher(ErreurApi.message(r), false);
                }
            }

            @Override
            public void onFailure(Call<List<Modeles.MedecinDisponible>> call, Throwable t) {
                if (numero != numeroRequete) return;
                adapter.remplacer(null);
                afficher(ErreurApi.reseau(t), false);
            }
        });
    }

    // ---------- Créneaux d'un médecin ----------
    private void ouvrirCreneaux(final Modeles.MedecinDisponible m) {
        View v = getLayoutInflater().inflate(R.layout.dialog_creneaux, null);
        TextView dJour = v.findViewById(R.id.dJour);
        final TextView dEtat = v.findViewById(R.id.dEtat);
        final RecyclerView dListe = v.findViewById(R.id.dListe);

        dJour.setText(Format.dateLongue(dateIso));
        dEtat.setText(T.t("Chargement…"));

        final AlertDialog dialogue = new AlertDialog.Builder(this)
                .setTitle(T.t("Dr") + " " + m.prenom + " " + m.nom)
                .setView(v)
                .setNegativeButton(T.t("Fermer"), null)
                .create();

        final CreneauAdapter ca = new CreneauAdapter(c -> {
            dialogue.dismiss();
            confirmer(m, c);
        });
        dListe.setLayoutManager(new GridLayoutManager(this, 3));
        dListe.setAdapter(ca);
        dialogue.show();

        api().creneauxMedecin(m.id, dateIso).enqueue(new Callback<List<Modeles.Creneau>>() {
            @Override
            public void onResponse(Call<List<Modeles.Creneau>> call, Response<List<Modeles.Creneau>> r) {
                if (r.isSuccessful() && r.body() != null) {
                    List<Modeles.Creneau> libres = new ArrayList<>();
                    for (Modeles.Creneau c : r.body()) {
                        if (c.libre) libres.add(c);
                    }
                    ca.remplacer(libres);
                    if (libres.isEmpty()) {
                        dEtat.setText(T.t("Aucun créneau libre ce jour-là."));
                    } else {
                        dEtat.setText(T.t("Choisissez une heure :"));
                    }
                    if (libres.size() > 12) {
                        dListe.getLayoutParams().height = dp(300);
                        dListe.requestLayout();
                    }
                } else {
                    dEtat.setText(ErreurApi.message(r));
                }
            }

            @Override
            public void onFailure(Call<List<Modeles.Creneau>> call, Throwable t) {
                dEtat.setText(ErreurApi.reseau(t));
            }
        });
    }

    // ---------- Confirmation ----------
    private void confirmer(final Modeles.MedecinDisponible m, final Modeles.Creneau creneau) {
        View v = getLayoutInflater().inflate(R.layout.dialog_confirmation, null);
        TextView resume = v.findViewById(R.id.cResume);
        final EditText motif = v.findViewById(R.id.cMotif);
        final TextView erreur = v.findViewById(R.id.cErreur);

        resume.setText(T.t("Dr") + " " + m.prenom + " " + m.nom + "\n"
                + m.specialite + "\n"
                + Format.dateLongue(dateIso) + " · " + Format.heure(creneau.heureDebut));
        motif.setHint(T.t("Motif de la consultation (facultatif)"));

        final AlertDialog dialogue = new AlertDialog.Builder(this)
                .setTitle(T.t("Confirmer le rendez-vous"))
                .setView(v)
                .setNegativeButton(T.t("Annuler"), null)
                .setPositiveButton(T.t("Confirmer"), null)
                .create();
        dialogue.show();

        final View bouton = dialogue.getButton(AlertDialog.BUTTON_POSITIVE);
        bouton.setOnClickListener(b -> {
            erreur.setVisibility(View.GONE);
            bouton.setEnabled(false);   // évite un double envoi
            String texte = motif.getText().toString().trim();
            Modeles.RendezVousRequest req = new Modeles.RendezVousRequest(
                    m.id, dateIso, creneau.heureDebut, texte.isEmpty() ? null : texte);

            api().reserver(req).enqueue(new Callback<Modeles.RendezVous>() {
                @Override
                public void onResponse(Call<Modeles.RendezVous> call, Response<Modeles.RendezVous> r) {
                    if (r.isSuccessful() && r.body() != null) {
                        dialogue.dismiss();
                        afficherTicket(r.body());
                        chargerMedecins();
                    } else {
                        bouton.setEnabled(true);
                        erreur.setText(ErreurApi.message(r));
                        erreur.setVisibility(View.VISIBLE);
                        if (r.code() == 409) chargerMedecins();   // créneau pris entre-temps
                    }
                }

                @Override
                public void onFailure(Call<Modeles.RendezVous> call, Throwable t) {
                    bouton.setEnabled(true);
                    erreur.setText(ErreurApi.reseau(t));
                    erreur.setVisibility(View.VISIBLE);
                }
            });
        });
    }

    // ---------- Ticket ----------
    private void afficherTicket(Modeles.RendezVous r) {
        View v = getLayoutInflater().inflate(R.layout.dialog_ticket, null);
        ((TextView) v.findViewById(R.id.tLibelle)).setText(T.t("Votre ticket"));
        ((TextView) v.findViewById(R.id.tNumero)).setText(r.ticketNumero == null ? "—" : r.ticketNumero);
        ((TextView) v.findViewById(R.id.tMedecin)).setText(T.t("Dr") + " " + r.medecin);
        ((TextView) v.findViewById(R.id.tQuand)).setText(Format.dateLongue(r.date) + " · " + Format.heure(r.heureDebut));
        ((TextView) v.findViewById(R.id.tAide)).setText(
                T.t("Votre rendez-vous est confirmé. Suivez votre position dans « Ma file d'attente »."));

        new AlertDialog.Builder(this)
                .setTitle(T.t("Rendez-vous confirmé"))
                .setView(v)
                .setNegativeButton(T.t("Fermer"), null)
                .setPositiveButton(T.t("Ma file d'attente"),
                        (d, w) -> startActivity(new Intent(this, FileAttenteActivity.class)))
                .show();
    }

    // ---------- Message ----------
    private void afficher(String texte, boolean succes) {
        message.setText(texte);
        message.setTextColor(ContextCompat.getColor(this, succes ? R.color.bleu : R.color.rouge));
        message.setVisibility(View.VISIBLE);
    }
}
