package com.salamti.mobile;

import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.google.gson.Gson;
import com.salamti.mobile.api.Modeles;
import com.salamti.mobile.util.Format;
import com.salamti.mobile.util.T;
import com.salamti.mobile.util.Ui;

/** Détail d'une prescription : informations, allergie et liste complète des médicaments. */
public class PrescriptionDetailActivity extends AppCompatActivity {

    public static final String EXTRA_JSON = "prescription";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_prescription_detail);
        Ui.margesSysteme(findViewById(R.id.entete), true, false);
        Ui.margesSysteme(findViewById(R.id.corps), false, true);
        Ui.iconesStatut(this, true);

        ((TextView) findViewById(R.id.titre)).setText(T.t("Détail de la prescription"));
        findViewById(R.id.btnRetour).setOnClickListener(v -> finish());

        Modeles.PrescriptionResponse p = null;
        try {
            p = new Gson().fromJson(getIntent().getStringExtra(EXTRA_JSON), Modeles.PrescriptionResponse.class);
        } catch (Exception ignore) {
        }
        if (p == null) {
            finish();
            return;
        }

        String jour = p.date != null && p.date.length() >= 10 ? Format.dateLongue(p.date.substring(0, 10)) : "";
        ((TextView) findViewById(R.id.sousTitre)).setText(jour);

        if (p.allergies != null && !p.allergies.trim().isEmpty()) {
            TextView b = findViewById(R.id.bandeauAllergie);
            b.setText(T.t("Votre allergie : ") + p.allergies);
            b.setVisibility(View.VISIBLE);
        }

        ((TextView) findViewById(R.id.titreInfos)).setText(T.t("INFORMATIONS"));
        ((TextView) findViewById(R.id.dDate)).setText(T.t("Date : ") + jour);
        ((TextView) findViewById(R.id.dMedecin)).setText(T.t("Médecin : ") + T.t("Dr") + " " + p.medecin);
        ((TextView) findViewById(R.id.dSpecialite)).setText(T.t("Spécialité : ") + p.specialite);
        ((TextView) findViewById(R.id.dDiagnostic)).setText(T.t("Diagnostic : ") + p.diagnostic);

        int n = p.lignes == null ? 0 : p.lignes.size();
        ((TextView) findViewById(R.id.titreMedicaments)).setText(T.t("MÉDICAMENTS") + " (" + n + ")");
        LinearLayout liste = findViewById(R.id.listeMedicaments);
        if (p.lignes == null) return;
        for (Modeles.LignePrescription l : p.lignes) {
            LinearLayout carte = new LinearLayout(this);
            carte.setOrientation(LinearLayout.VERTICAL);
            carte.setBackgroundResource(R.drawable.fond_carte_douce);
            carte.setElevation(dp(2));
            int pad = dp(16);
            carte.setPadding(pad, pad, pad, pad);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = dp(12);
            carte.setLayoutParams(lp);

            TextView nom = new TextView(this);
            nom.setText(l.medicament);
            nom.setTextSize(16);
            nom.setTypeface(nom.getTypeface(), android.graphics.Typeface.BOLD);
            nom.setTextColor(ContextCompat.getColor(this, R.color.bleu_fonce));
            carte.addView(nom);

            TextView pos = new TextView(this);
            pos.setText(T.t("Posologie : ") + l.posologie);
            pos.setTextSize(14);
            pos.setPadding(0, dp(6), 0, 0);
            pos.setTextColor(ContextCompat.getColor(this, R.color.bleu_fonce));
            carte.addView(pos);

            TextView dur = new TextView(this);
            dur.setText(T.t("Durée : ") + l.duree);
            dur.setTextSize(14);
            dur.setPadding(0, dp(2), 0, 0);
            dur.setTextColor(ContextCompat.getColor(this, R.color.bleu_fonce));
            carte.addView(dur);

            liste.addView(carte);
        }
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}
