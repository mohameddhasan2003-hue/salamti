package com.salamti.mobile;

import com.salamti.mobile.util.Langue;
import com.salamti.mobile.util.T;

import android.content.Intent;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import com.salamti.mobile.util.SessionManager;
import com.salamti.mobile.util.Ui;

public class AccueilActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Déjà connecté : on ouvre directement l'espace.
        if (new SessionManager(this).estConnecte()) {
            Ui.allerEspace(this);
            finish();
            return;
        }

        setContentView(R.layout.activity_accueil);
        Ui.margesSysteme(findViewById(R.id.contenu), true, false);
        Ui.margesSysteme(findViewById(R.id.carte), false, true);
        Ui.margesSysteme(findViewById(R.id.barreLangue), true, false);
        Langue.brancher(this, findViewById(R.id.langue));

        findViewById(R.id.btnConnexion).setOnClickListener(v ->
                startActivity(new Intent(this, ConnexionActivity.class)));
        findViewById(R.id.btnCreer).setOnClickListener(v ->
                startActivity(new Intent(this, InscriptionActivity.class)));
    }
}