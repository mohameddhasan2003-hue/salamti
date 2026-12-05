package com.salamti.mobile;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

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

/** Accueil de l'administrateur : gestion (comptes, médecins, référentiels) et suivi (agenda, file). */
public class EspaceAdminActivity extends AppCompatActivity {

    private SessionManager session;
    private TextView bienvenue, avatar, adminTitre;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        session = new SessionManager(this);
        if (!session.estConnecte()) {
            retourAccueil();
            return;
        }

        setContentView(R.layout.activity_espace_admin);
        Ui.margesSysteme(findViewById(R.id.entete), true, false);
        Ui.iconesStatut(this, true);
        Nav.admin(this, R.id.nav_accueil);

        bienvenue = findViewById(R.id.bienvenue);
        avatar = findViewById(R.id.avatar);
        ((TextView) findViewById(R.id.salut)).setText(T.t("Bonjour,"));
        ((TextView) findViewById(R.id.role)).setText(T.role(session.getRole()));
        avatar.setOnClickListener(v -> startActivity(new Intent(this, ProfilActivity.class)));

        ((TextView) findViewById(R.id.adminLibelle)).setText(T.t("AUJOURD'HUI"));
        adminTitre = findViewById(R.id.adminTitre);
        adminTitre.setText(Format.dateLongue(Format.dateIso(Format.aujourdhui())));
        ((TextView) findViewById(R.id.titreActivite)).setText(T.t("Activité du jour"));
        ((TextView) findViewById(R.id.titreGestion)).setText(T.t("Gestion"));
        ((TextView) findViewById(R.id.titreSuivi)).setText(T.t("Suivi"));

        brancher(R.id.carteComptes, R.drawable.ic_profil, "Comptes", "Activer ou désactiver", ComptesActivity.class, null);
        brancher(R.id.carteMedecins, R.drawable.ic_soin, "Médecins", "Ajouter et modifier", MedecinsActivity.class, null);
        brancher(R.id.carteServices, R.drawable.ic_accueil, "Services", "Référentiel", ReferentielActivity.class, "SERVICE");
        brancher(R.id.carteSpecialites, R.drawable.ic_ajout, "Spécialités", "Référentiel", ReferentielActivity.class, "SPECIALITE");
        brancher(R.id.carteAgenda, R.drawable.ic_agenda, "Agenda d'un médecin", "Créneaux et patients", AgendaAdminActivity.class, null);
        brancher(R.id.carteFile, R.drawable.ic_file, "File d'attente", "Suivi en direct", FileAdminActivity.class, null);
        brancher(R.id.carteFactures, R.drawable.ic_facture, "Factures", "Du jour et paiements", FacturesAdminActivity.class, null);
        brancher(R.id.carteProfil, R.drawable.ic_profil, "Mon profil", "Mes informations", ProfilActivity.class, null);

        findViewById(R.id.btnDeconnexion).setOnClickListener(v -> {
            session.fermer();
            retourAccueil();
        });
    }

    private void brancher(int idCarte, int icone, String titre, String sous, final Class<?> ecran, final String type) {
        View carte = findViewById(idCarte);
        ((ImageView) carte.findViewById(R.id.carteIcone)).setImageResource(icone);
        ((TextView) carte.findViewById(R.id.carteTitre)).setText(T.t(titre));
        ((TextView) carte.findViewById(R.id.carteSous)).setText(T.t(sous));
        carte.setOnClickListener(v -> {
            Intent i = new Intent(this, ecran);
            if (type != null) i.putExtra(ReferentielActivity.EXTRA_TYPE, type);
            startActivity(i);
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (bienvenue != null) {
            bienvenue.setText(session.getNomComplet());
            avatar.setText(Format.initiales(session.getPrenom(), session.getNom()));
            chargerResume();
        }
    }

    /** Tableau de bord du jour : chiffres clés, rendez-vous et facturation (chaque bloc ouvre son détail). */
    private void chargerResume() {
        ApiClient.get(this).tableauDeBord().enqueue(new Callback<Modeles.TableauDeBord>() {
            @Override
            public void onResponse(Call<Modeles.TableauDeBord> call, Response<Modeles.TableauDeBord> r) {
                if (!r.isSuccessful() || r.body() == null) return;
                Modeles.TableauDeBord t = r.body();
                int file = t.fileEnAttente + t.fileEnConsultation;

                kpi(R.id.kpiPatients, String.valueOf(t.patients), "Patients actifs", v -> {
                    Intent i = new Intent(EspaceAdminActivity.this, ComptesActivity.class);
                    i.putExtra("role", "PATIENT");
                    startActivity(i);
                });
                kpi(R.id.kpiMedecins, t.medecinsEnService + " / " + t.medecinsActifs, "Médecins en service",
                        v -> startActivity(new Intent(EspaceAdminActivity.this, MedecinsServiceActivity.class)));
                kpi(R.id.kpiFile, String.valueOf(file), "Patients dans la file",
                        v -> startActivity(new Intent(EspaceAdminActivity.this, FileAdminActivity.class)));

                // Rendez-vous du jour
                ((TextView) findViewById(R.id.titreRdv)).setText(T.t("RENDEZ-VOUS DU JOUR"));
                ((TextView) findViewById(R.id.rdvTotal)).setText(String.valueOf(t.rdvTotal));
                ((TextView) findViewById(R.id.rdvTotalLibelle)).setText(T.t("rendez-vous"));
                barre(R.id.barreRdv, new int[]{R.color.vert, R.color.bleu, R.color.rouge},
                        new double[]{t.rdvTermines, t.rdvConfirmes, t.rdvAnnules});
                legende(R.id.legTermines, R.color.vert, "Terminés", String.valueOf(t.rdvTermines));
                legende(R.id.legConfirmes, R.color.bleu, "À venir", String.valueOf(t.rdvConfirmes));
                legende(R.id.legAnnules, R.color.rouge, "Annulés", String.valueOf(t.rdvAnnules));
                findViewById(R.id.carteRdv).setOnClickListener(
                        v -> startActivity(new Intent(EspaceAdminActivity.this, RendezVousJourActivity.class)));

                // Facturation du jour
                ((TextView) findViewById(R.id.titreFact)).setText(T.t("FACTURATION DU JOUR"));
                TextView montant = findViewById(R.id.factMontant);
                montant.setText(Format.montant(t.montantEncaisse));
                montant.setTextColor(ContextCompat.getColor(EspaceAdminActivity.this, R.color.vert));
                ((TextView) findViewById(R.id.factMontantLibelle)).setText(T.t("encaissés"));
                barre(R.id.barreFact, new int[]{R.color.vert, R.color.rouge},
                        new double[]{t.montantEncaisse, t.montantImpaye});
                legende(R.id.legPayees, R.color.vert, T.f("Payées (%d)", t.facturesPayees),
                        Format.montant(t.montantEncaisse));
                legende(R.id.legImpayees, R.color.rouge, T.f("À encaisser (%d)", t.facturesImpayees),
                        Format.montant(t.montantImpaye));
                ((TextView) findViewById(R.id.factResume)).setText(T.f("%d factures émises aujourd'hui", t.facturesNombre));
                findViewById(R.id.carteFacturation).setOnClickListener(
                        v -> startActivity(new Intent(EspaceAdminActivity.this, FacturesAdminActivity.class)));
            }

            @Override
            public void onFailure(Call<Modeles.TableauDeBord> call, Throwable t) {
            }
        });
    }

    private void kpi(int id, String valeur, String libelle, View.OnClickListener action) {
        View v = findViewById(id);
        ((TextView) v.findViewById(R.id.kpiValeur)).setText(valeur);
        ((TextView) v.findViewById(R.id.kpiLibelle)).setText(T.t(libelle));
        v.setOnClickListener(action);
    }

    /** Barre empilée : chaque segment a une largeur proportionnelle à sa valeur. */
    private void barre(int idBarre, int[] couleurs, double[] valeurs) {
        LinearLayout b = findViewById(idBarre);
        b.removeAllViews();
        for (int i = 0; i < valeurs.length; i++) {
            if (valeurs[i] <= 0) continue;
            View segment = new View(this);
            segment.setBackgroundColor(ContextCompat.getColor(this, couleurs[i]));
            b.addView(segment, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, (float) valeurs[i]));
        }
    }

    private void legende(int id, int couleur, String libelle, String valeur) {
        View v = findViewById(id);
        v.findViewById(R.id.legPoint).setBackgroundTintList(
                ColorStateList.valueOf(ContextCompat.getColor(this, couleur)));
        ((TextView) v.findViewById(R.id.legLibelle)).setText(T.t(libelle));
        ((TextView) v.findViewById(R.id.legValeur)).setText(valeur);
    }

    private void retourAccueil() {
        Intent i = new Intent(this, AccueilActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(i);
        finish();
    }
}
