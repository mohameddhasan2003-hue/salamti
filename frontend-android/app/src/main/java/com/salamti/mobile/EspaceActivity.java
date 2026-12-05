package com.salamti.mobile;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.salamti.mobile.api.ApiClient;
import com.salamti.mobile.api.Modeles;
import com.salamti.mobile.util.Format;
import com.salamti.mobile.util.Nav;
import com.salamti.mobile.util.SessionManager;
import com.salamti.mobile.util.T;
import com.salamti.mobile.util.Ui;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class EspaceActivity extends AppCompatActivity {

    private SessionManager session;
    private boolean patient;
    private TextView bienvenue, avatar, prochainLibelle, prochainTitre, prochainDetails;
    private MaterialButton btnProchain, btnMed;
    private TextView medLibelle, medTitre, medDetails;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        session = new SessionManager(this);
        if (!session.estConnecte()) {
            retourAccueil();
            return;
        }

        if ("ADMINISTRATEUR".equals(session.getRole())) {
            startActivity(new Intent(this, EspaceAdminActivity.class));
            finish();
            return;
        }

        setContentView(R.layout.activity_espace);
        Ui.margesSysteme(findViewById(R.id.entete), true, false);
        Ui.iconesStatut(this, true);

        patient = "PATIENT".equals(session.getRole());

        bienvenue = findViewById(R.id.bienvenue);
        avatar = findViewById(R.id.avatar);
        ((TextView) findViewById(R.id.salut)).setText(T.t("Bonjour,"));
        ((TextView) findViewById(R.id.role)).setText(T.role(session.getRole()));
        avatar.setOnClickListener(v -> startActivity(new Intent(this, ProfilActivity.class)));

        findViewById(R.id.blocPatient).setVisibility(patient ? View.VISIBLE : View.GONE);
        findViewById(R.id.blocMedecin).setVisibility(patient ? View.GONE : View.VISIBLE);

        if (!patient) {
            Nav.medecin(this, R.id.nav_accueil);
            medLibelle = findViewById(R.id.medLibelle);
            medTitre = findViewById(R.id.medTitre);
            medDetails = findViewById(R.id.medDetails);
            btnMed = findViewById(R.id.btnMed);
            ((TextView) findViewById(R.id.titreRaccourcisMed)).setText(T.t("Accès rapide"));
            btnMed.setText(T.t("Voir mon planning"));
            btnMed.setOnClickListener(v -> startActivity(new Intent(this, PlanningActivity.class)));
            medLibelle.setText(T.t("AUJOURD'HUI"));
            medTitre.setText(T.t("Chargement…"));
            medDetails.setText("");

            brancherCarte(R.id.carteMedPlanning, R.drawable.ic_agenda, "Mon planning",
                    "Rendez-vous et consultations", PlanningActivity.class);
            brancherCarte(R.id.carteMedCalendrier, R.drawable.ic_horloge, "Mon calendrier",
                    "Horaires et durée", CalendrierActivity.class);
            brancherCarte(R.id.carteMedProfil, R.drawable.ic_profil, "Mon profil",
                    "Mes informations", ProfilActivity.class);
        }

        if (patient) {
            Nav.patient(this, R.id.nav_accueil);
            ((TextView) findViewById(R.id.titreRaccourcis)).setText(T.t("Accès rapide"));

            prochainLibelle = findViewById(R.id.prochainLibelle);
            prochainTitre = findViewById(R.id.prochainTitre);
            prochainDetails = findViewById(R.id.prochainDetails);
            btnProchain = findViewById(R.id.btnProchain);
            afficherChargement();

            brancherCarte(R.id.carteRendezVous, R.drawable.ic_ajout, "Prendre un rendez-vous",
                    "Choisir un médecin et un créneau", ReservationActivity.class);
            brancherCarte(R.id.carteMesRendezVous, R.drawable.ic_agenda, "Mes rendez-vous",
                    "À venir et passés", MesRendezVousActivity.class);
            brancherCarte(R.id.carteFile, R.drawable.ic_file, "Ma file d'attente",
                    "Ma position en direct", FileAttenteActivity.class);
            brancherCarte(R.id.carteProfil, R.drawable.ic_profil, "Mon profil",
                    "Mes informations", ProfilActivity.class);
            brancherCarte(R.id.cartePrescriptions, R.drawable.ic_soin, "Mes prescriptions",
                    "Mes traitements", PrescriptionsActivity.class);
            brancherCarte(R.id.carteFactures, R.drawable.ic_facture, "Mes factures",
                    "Payées et à payer", FacturesActivity.class);
        }

        findViewById(R.id.btnDeconnexion).setOnClickListener(v -> {
            session.fermer();
            retourAccueil();
        });
    }

    /** Remplit une tuile du menu (icône, titre, sous-titre) et ouvre l'écran voulu au clic. */
    private void brancherCarte(int idCarte, int icone, String titre, String sousTitre, final Class<?> ecran) {
        View carte = findViewById(idCarte);
        ((ImageView) carte.findViewById(R.id.carteIcone)).setImageResource(icone);
        ((TextView) carte.findViewById(R.id.carteTitre)).setText(T.t(titre));
        ((TextView) carte.findViewById(R.id.carteSous)).setText(T.t(sousTitre));
        carte.setOnClickListener(v -> startActivity(new Intent(this, ecran)));
    }

    /** Au retour d'un autre écran, le nom ou les rendez-vous ont pu changer. */
    @Override
    protected void onResume() {
        super.onResume();
        if (bienvenue != null) {
            bienvenue.setText(session.getNomComplet());
            avatar.setText(Format.initiales(session.getPrenom(), session.getNom()));
        }
        if (patient && btnProchain != null) {
            chargerProchain();
        }
        if (!patient && btnMed != null) {
            chargerAujourdhui();
        }
    }

    // ---------- Carte « Prochain rendez-vous » ----------
    private void afficherChargement() {
        prochainLibelle.setText(T.t("PROCHAIN RENDEZ-VOUS"));
        prochainTitre.setText(T.t("Chargement…"));
        prochainDetails.setText("");
        btnProchain.setVisibility(View.INVISIBLE);
    }

    private void afficherAucun() {
        prochainLibelle.setText(T.t("PROCHAIN RENDEZ-VOUS"));
        prochainTitre.setText(T.t("Aucun rendez-vous à venir"));
        prochainDetails.setText(T.t("Réservez votre prochaine consultation en quelques secondes."));
        btnProchain.setText(T.t("Prendre un rendez-vous"));
        btnProchain.setOnClickListener(v -> startActivity(new Intent(this, ReservationActivity.class)));
        btnProchain.setVisibility(View.VISIBLE);
    }

    private void afficherProchain(Modeles.RendezVous r) {
        prochainLibelle.setText(T.t("PROCHAIN RENDEZ-VOUS"));
        prochainTitre.setText(T.t("Dr") + " " + r.medecin);
        String ticket = r.ticketNumero == null ? "" : "\n" + T.t("Ticket : ") + r.ticketNumero;
        prochainDetails.setText(Format.dateLongue(r.date) + " · " + Format.heure(r.heureDebut) + ticket);
        btnProchain.setText(T.t("Voir ma file d'attente"));
        btnProchain.setOnClickListener(v -> startActivity(new Intent(this, FileAttenteActivity.class)));
        btnProchain.setVisibility(View.VISIBLE);
    }

    private void chargerProchain() {
        ApiClient.get(this).mesRendezVous().enqueue(new Callback<Modeles.MesRendezVous>() {
            @Override
            public void onResponse(Call<Modeles.MesRendezVous> call, Response<Modeles.MesRendezVous> r) {
                if (r.isSuccessful() && r.body() != null && r.body().aVenir != null && !r.body().aVenir.isEmpty()) {
                    afficherProchain(r.body().aVenir.get(0));
                } else {
                    afficherAucun();
                }
            }

            @Override
            public void onFailure(Call<Modeles.MesRendezVous> call, Throwable t) {
                afficherAucun();
            }
        });
    }

    // ---------- Médecin : résumé du jour ----------
    private void chargerAujourdhui() {
        String jour = Format.dateIso(Format.aujourdhui());
        ApiClient.get(this).monPlanning(jour).enqueue(new Callback<java.util.List<Modeles.RendezVous>>() {
            @Override
            public void onResponse(Call<java.util.List<Modeles.RendezVous>> call,
                                   Response<java.util.List<Modeles.RendezVous>> r) {
                if (!r.isSuccessful() || r.body() == null) {
                    medTitre.setText(T.t("Aucun rendez-vous aujourd'hui"));
                    return;
                }
                int total = 0;
                Modeles.RendezVous prochain = null;
                for (Modeles.RendezVous rv : r.body()) {
                    if ("ANNULE".equals(rv.statut)) continue;
                    total++;
                    boolean actif = "EN_ATTENTE".equals(rv.ticketStatut) || "EN_COURS".equals(rv.ticketStatut);
                    if (prochain == null && actif) prochain = rv;
                }
                if (total == 0) {
                    medTitre.setText(T.t("Aucun rendez-vous aujourd'hui"));
                    medDetails.setText(T.t("Profitez de votre journée."));
                } else {
                    medTitre.setText(T.f("%d rendez-vous aujourd'hui", total));
                    medDetails.setText(prochain == null
                            ? T.t("Toutes les consultations sont terminées.")
                            : T.t("Prochain patient : ") + prochain.patient + " · " + Format.heure(prochain.heureDebut));
                }
            }

            @Override
            public void onFailure(Call<java.util.List<Modeles.RendezVous>> call, Throwable t) {
                medTitre.setText(T.t("Aucun rendez-vous aujourd'hui"));
            }
        });
    }

    private void retourAccueil() {
        Intent i = new Intent(this, AccueilActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(i);
        finish();
    }
}
