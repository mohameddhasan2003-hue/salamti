package com.salamti.mobile;

import android.os.Bundle;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.google.android.material.button.MaterialButton;
import com.salamti.mobile.api.ApiClient;
import com.salamti.mobile.api.ErreurApi;
import com.salamti.mobile.api.Modeles;
import com.salamti.mobile.util.Format;
import com.salamti.mobile.util.T;
import com.salamti.mobile.util.Ui;

import java.util.ArrayList;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/** Dossier du patient, saisie de la consultation (diagnostic obligatoire) et prescription. */
public class ConsultationActivity extends AppCompatActivity {

    public static final String EXTRA_RDV = "rdv";
    public static final String EXTRA_PATIENT_ID = "patientId";
    public static final String EXTRA_NOM = "nom";
    public static final String EXTRA_SAISIE = "saisie";

    private long rdvId, patientId;
    private boolean saisie;
    private Modeles.DossierResponse dossier;
    private final List<Modeles.LignePrescription> lignes = new ArrayList<>();

    private TextView bandeauAllergie, identite, infosPatient, motifRdv, derniere, infoSaisie, rappelAllergie,
            videLignes, messageConsultation, messagePrescription;
    private EditText motif, examen, diagnostic, notes;
    private LinearLayout listeLignes;
    private MaterialButton btnHistorique, btnEnregistrer, btnAjouter, btnEnvoyer;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_consultation);
        Ui.margesSysteme(findViewById(R.id.entete), true, false);
        Ui.margesSysteme(findViewById(R.id.corps), false, true);
        Ui.iconesStatut(this, true);

        rdvId = getIntent().getLongExtra(EXTRA_RDV, 0);
        patientId = getIntent().getLongExtra(EXTRA_PATIENT_ID, 0);
        saisie = getIntent().getBooleanExtra(EXTRA_SAISIE, false);
        String nom = getIntent().getStringExtra(EXTRA_NOM);

        ((TextView) findViewById(R.id.titre)).setText(nom == null ? T.t("Consultation") : nom);
        ((TextView) findViewById(R.id.sousTitre)).setText(T.t("Dossier, consultation et prescription"));
        findViewById(R.id.btnRetour).setOnClickListener(v -> finish());

        bandeauAllergie = findViewById(R.id.bandeauAllergie);
        identite = findViewById(R.id.identite);
        infosPatient = findViewById(R.id.infosPatient);
        motifRdv = findViewById(R.id.motifRdv);
        derniere = findViewById(R.id.derniere);
        infoSaisie = findViewById(R.id.infoSaisie);
        rappelAllergie = findViewById(R.id.rappelAllergie);
        videLignes = findViewById(R.id.videLignes);
        messageConsultation = findViewById(R.id.messageConsultation);
        messagePrescription = findViewById(R.id.messagePrescription);
        motif = findViewById(R.id.motif);
        examen = findViewById(R.id.examen);
        diagnostic = findViewById(R.id.diagnostic);
        notes = findViewById(R.id.notes);
        listeLignes = findViewById(R.id.listeLignes);
        btnHistorique = findViewById(R.id.btnHistorique);
        btnEnregistrer = findViewById(R.id.btnEnregistrer);
        btnAjouter = findViewById(R.id.btnAjouter);
        btnEnvoyer = findViewById(R.id.btnEnvoyer);

        ((TextView) findViewById(R.id.titreDossier)).setText(T.t("DOSSIER DU PATIENT"));
        ((TextView) findViewById(R.id.titreConsultation)).setText(T.t("CONSULTATION"));
        ((TextView) findViewById(R.id.titrePrescription)).setText(T.t("PRESCRIPTION"));
        ((TextView) findViewById(R.id.lbl_motif)).setText(T.t("Motif"));
        ((TextView) findViewById(R.id.lbl_examen)).setText(T.t("Examen clinique"));
        ((TextView) findViewById(R.id.lbl_diagnostic)).setText(T.t("Diagnostic (obligatoire)"));
        ((TextView) findViewById(R.id.lbl_notes)).setText(T.t("Notes"));
        btnHistorique.setText(T.t("Voir l'historique médical"));
        btnEnregistrer.setText(T.t("Enregistrer la consultation"));
        btnAjouter.setText(T.t("+ Ajouter un médicament"));
        btnEnvoyer.setText(T.t("Envoyer la prescription"));
        videLignes.setText(T.t("Aucun médicament pour le moment."));
        derniere.setText(T.t("Chargement…"));

        btnHistorique.setOnClickListener(v -> montrerHistorique());
        btnEnregistrer.setOnClickListener(v -> enregistrer());
        btnAjouter.setOnClickListener(v -> dialogueMedicament());
        btnEnvoyer.setOnClickListener(v -> envoyer());

        if (!saisie) {
            infoSaisie.setText(T.t("Démarrez la consultation depuis le planning pour la saisir."));
            for (EditText e : new EditText[]{motif, examen, diagnostic, notes}) e.setEnabled(false);
            btnEnregistrer.setVisibility(View.GONE);
            btnAjouter.setVisibility(View.GONE);
            btnEnvoyer.setVisibility(View.GONE);
        } else {
            infoSaisie.setVisibility(View.GONE);
        }
        rafraichirLignes();
        chargerDossier();
    }

    // ---------- Chargement ----------
    private void chargerDossier() {
        ApiClient.get(this).dossier(patientId).enqueue(new Callback<Modeles.DossierResponse>() {
            @Override
            public void onResponse(Call<Modeles.DossierResponse> call, Response<Modeles.DossierResponse> r) {
                if (r.isSuccessful() && r.body() != null) {
                    dossier = r.body();
                    afficherDossier();
                } else {
                    derniere.setText(ErreurApi.message(r));
                }
                chargerConsultation();
            }

            @Override
            public void onFailure(Call<Modeles.DossierResponse> call, Throwable t) {
                derniere.setText(ErreurApi.reseau(t));
            }
        });
    }

    private void afficherDossier() {
        Modeles.DossierResponse d = dossier;
        boolean allergie = d.allergies != null && !d.allergies.trim().isEmpty();
        if (allergie) {
            bandeauAllergie.setText(T.t("Allergie : ") + d.allergies);
            bandeauAllergie.setVisibility(View.VISIBLE);
            rappelAllergie.setText(T.t("Attention, allergie : ") + d.allergies);
            rappelAllergie.setVisibility(View.VISIBLE);
        } else {
            rappelAllergie.setVisibility(View.GONE);
        }
        identite.setText(d.prenom + " " + d.nom);
        StringBuilder sb = new StringBuilder();
        if (d.dateNaissance != null) sb.append(T.t("Né(e) le ")).append(Format.dateLongue(d.dateNaissance));
        if (d.telephone != null && !d.telephone.isEmpty()) {
            if (sb.length() > 0) sb.append("\n");
            sb.append(d.telephone);
        }
        infosPatient.setText(sb.toString());
        infosPatient.setVisibility(sb.length() == 0 ? View.GONE : View.VISIBLE);
        boolean aMotif = d.motifRendezVous != null && !d.motifRendezVous.trim().isEmpty();
        motifRdv.setVisibility(aMotif ? View.VISIBLE : View.GONE);
        if (aMotif) motifRdv.setText(T.t("Motif du rendez-vous : ") + d.motifRendezVous);
        if (d.derniereConsultation == null) {
            derniere.setText(T.t("Aucune consultation précédente"));
        } else {
            derniere.setText(T.t("Dernière consultation : ") + jour(d.derniereConsultation.date)
                    + " · " + d.derniereConsultation.diagnostic);
        }
        boolean historique = d.historique != null && !d.historique.isEmpty();
        btnHistorique.setVisibility(historique ? View.VISIBLE : View.GONE);
        if (aMotif && motif.getText().toString().trim().isEmpty()) motif.setText(d.motifRendezVous);
    }

    private void chargerConsultation() {
        ApiClient.get(this).consultation(rdvId).enqueue(new Callback<Modeles.ConsultationResponse>() {
            @Override
            public void onResponse(Call<Modeles.ConsultationResponse> call, Response<Modeles.ConsultationResponse> r) {
                if (r.isSuccessful() && r.body() != null) {
                    Modeles.ConsultationResponse c = r.body();
                    if (c.motif != null) motif.setText(c.motif);
                    if (c.examenClinique != null) examen.setText(c.examenClinique);
                    if (c.diagnostic != null) diagnostic.setText(c.diagnostic);
                    if (c.notes != null) notes.setText(c.notes);
                    chargerPrescription();
                }
            }

            @Override
            public void onFailure(Call<Modeles.ConsultationResponse> call, Throwable t) {
            }
        });
    }

    private void chargerPrescription() {
        ApiClient.get(this).prescription(rdvId).enqueue(new Callback<Modeles.PrescriptionResponse>() {
            @Override
            public void onResponse(Call<Modeles.PrescriptionResponse> call, Response<Modeles.PrescriptionResponse> r) {
                if (r.isSuccessful() && r.body() != null && r.body().lignes != null) {
                    lignes.clear();
                    lignes.addAll(r.body().lignes);
                    rafraichirLignes();
                }
            }

            @Override
            public void onFailure(Call<Modeles.PrescriptionResponse> call, Throwable t) {
            }
        });
    }

    // ---------- Historique ----------
    private void montrerHistorique() {
        if (dossier == null || dossier.historique == null) return;
        StringBuilder sb = new StringBuilder();
        for (Modeles.HistoriqueItem h : dossier.historique) {
            if (sb.length() > 0) sb.append("\n\n");
            sb.append("• ").append(jour(h.date)).append(" · ").append(T.t("Dr")).append(" ").append(h.medecin);
            sb.append("\n").append(T.t("Diagnostic : ")).append(h.diagnostic);
            if (h.motif != null && !h.motif.isEmpty()) sb.append("\n").append(T.t("Motif : ")).append(h.motif);
            if (h.prescription != null && !h.prescription.isEmpty()) {
                sb.append("\n").append(T.t("Médicaments : "));
                for (int i = 0; i < h.prescription.size(); i++) {
                    Modeles.LignePrescription l = h.prescription.get(i);
                    sb.append(i == 0 ? "" : "; ").append(l.medicament).append(" (").append(l.posologie)
                            .append(", ").append(l.duree).append(")");
                }
            }
        }
        new AlertDialog.Builder(this)
                .setTitle(T.t("Historique médical"))
                .setMessage(sb.toString())
                .setPositiveButton(T.t("Fermer"), null)
                .show();
    }

    private String jour(String dateHeure) {
        if (dateHeure == null || dateHeure.length() < 10) return "";
        return Format.dateLongue(dateHeure.substring(0, 10));
    }

    // ---------- Consultation ----------
    private void enregistrer() {
        String diag = diagnostic.getText().toString().trim();
        if (diag.isEmpty()) {
            afficher(messageConsultation, T.t("Le diagnostic est obligatoire"), false);
            return;
        }
        btnEnregistrer.setEnabled(false);
        Modeles.ConsultationRequest req = new Modeles.ConsultationRequest(
                motif.getText().toString().trim(), examen.getText().toString().trim(), diag,
                notes.getText().toString().trim());
        ApiClient.get(this).enregistrerConsultation(rdvId, req).enqueue(new Callback<Modeles.ConsultationResponse>() {
            @Override
            public void onResponse(Call<Modeles.ConsultationResponse> call, Response<Modeles.ConsultationResponse> r) {
                btnEnregistrer.setEnabled(true);
                if (r.isSuccessful()) {
                    afficher(messageConsultation, T.t("Consultation enregistrée."), true);
                } else {
                    afficher(messageConsultation, ErreurApi.message(r), false);
                }
            }

            @Override
            public void onFailure(Call<Modeles.ConsultationResponse> call, Throwable t) {
                btnEnregistrer.setEnabled(true);
                afficher(messageConsultation, ErreurApi.reseau(t), false);
            }
        });
    }

    // ---------- Prescription ----------
    private void rafraichirLignes() {
        listeLignes.removeAllViews();
        videLignes.setVisibility(lignes.isEmpty() ? View.VISIBLE : View.GONE);
        for (int i = 0; i < lignes.size(); i++) {
            final int index = i;
            Modeles.LignePrescription l = lignes.get(i);
            LinearLayout ligne = new LinearLayout(this);
            ligne.setOrientation(LinearLayout.HORIZONTAL);
            ligne.setGravity(Gravity.CENTER_VERTICAL);
            ligne.setPadding(0, dp(8), 0, dp(8));

            TextView texte = new TextView(this);
            texte.setText(l.medicament + "\n" + l.posologie + " · " + l.duree);
            texte.setTextColor(ContextCompat.getColor(this, R.color.bleu_fonce));
            texte.setTextSize(14);
            ligne.addView(texte, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

            if (saisie) {
                TextView croix = new TextView(this);
                croix.setText("✕");
                croix.setTextColor(ContextCompat.getColor(this, R.color.rouge));
                croix.setTextSize(18);
                croix.setPadding(dp(12), dp(4), dp(4), dp(4));
                croix.setOnClickListener(v -> {
                    lignes.remove(index);
                    rafraichirLignes();
                });
                ligne.addView(croix);
            }
            listeLignes.addView(ligne);
        }
    }

    private void dialogueMedicament() {
        View vue = LayoutInflater.from(this).inflate(R.layout.dialog_medicament, null);
        final EditText m = vue.findViewById(R.id.dMedicament);
        final EditText p = vue.findViewById(R.id.dPosologie);
        final EditText d = vue.findViewById(R.id.dDuree);
        m.setHint(T.t("Médicament (ex. Paracétamol 1 g)"));
        p.setHint(T.t("Posologie (ex. 3 fois par jour)"));
        d.setHint(T.t("Durée (ex. 5 jours)"));
        final AlertDialog dialogue = new AlertDialog.Builder(this)
                .setTitle(T.t("Ajouter un médicament"))
                .setView(vue)
                .setNegativeButton(T.t("Annuler"), null)
                .setPositiveButton(T.t("Ajouter"), null)
                .create();
        dialogue.show();
        dialogue.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String a = m.getText().toString().trim(), b = p.getText().toString().trim(), c = d.getText().toString().trim();
            if (a.isEmpty() || b.isEmpty() || c.isEmpty()) {
                m.setError(a.isEmpty() ? T.t("Obligatoire") : null);
                p.setError(b.isEmpty() ? T.t("Obligatoire") : null);
                d.setError(c.isEmpty() ? T.t("Obligatoire") : null);
                return;
            }
            lignes.add(new Modeles.LignePrescription(a, b, c));
            rafraichirLignes();
            dialogue.dismiss();
        });
    }

    private void envoyer() {
        if (lignes.isEmpty()) {
            afficher(messagePrescription, T.t("Ajoutez au moins un médicament"), false);
            return;
        }
        btnEnvoyer.setEnabled(false);
        ApiClient.get(this).prescrire(rdvId, new Modeles.PrescriptionRequest(new ArrayList<>(lignes)))
                .enqueue(new Callback<Modeles.PrescriptionResponse>() {
                    @Override
                    public void onResponse(Call<Modeles.PrescriptionResponse> call, Response<Modeles.PrescriptionResponse> r) {
                        btnEnvoyer.setEnabled(true);
                        if (r.isSuccessful()) {
                            afficher(messagePrescription, T.t("Prescription envoyée au patient."), true);
                        } else {
                            afficher(messagePrescription, ErreurApi.message(r), false);
                        }
                    }

                    @Override
                    public void onFailure(Call<Modeles.PrescriptionResponse> call, Throwable t) {
                        btnEnvoyer.setEnabled(true);
                        afficher(messagePrescription, ErreurApi.reseau(t), false);
                    }
                });
    }

    private void afficher(TextView zone, String texte, boolean succes) {
        zone.setText(texte);
        zone.setTextColor(ContextCompat.getColor(this, succes ? R.color.vert : R.color.rouge));
        zone.setVisibility(View.VISIBLE);
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}
