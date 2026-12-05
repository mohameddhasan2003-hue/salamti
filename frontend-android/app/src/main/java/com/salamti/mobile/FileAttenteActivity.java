package com.salamti.mobile;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.salamti.mobile.api.ApiClient;
import com.salamti.mobile.api.ApiService;
import com.salamti.mobile.api.ErreurApi;
import com.salamti.mobile.api.Modeles;
import com.salamti.mobile.util.Nav;
import com.salamti.mobile.util.T;
import com.salamti.mobile.util.Ui;

import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * Ma file d'attente : la position est recalculée par le serveur (RG3).
 * Un patient ne peut pas la modifier : l'écran se contente de la lire et se rafraîchit seul.
 */
public class FileAttenteActivity extends AppCompatActivity {

    private static final long RAFRAICHISSEMENT_MS = 15_000;

    private TextView message, vide;
    private TicketAdapter adapter;
    private final Handler pause = new Handler(Looper.getMainLooper());
    private final Runnable rafraichir = new Runnable() {
        @Override
        public void run() {
            charger();
            pause.postDelayed(this, RAFRAICHISSEMENT_MS);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_file_attente);
        Ui.margesSysteme(findViewById(R.id.entete), true, false);
        Ui.iconesStatut(this, true);
        Nav.patient(this, R.id.nav_file);

        ((TextView) findViewById(R.id.titre)).setText(T.t("Ma file d'attente"));
        ((TextView) findViewById(R.id.sousTitre)).setText(
                T.t("Votre position est mise à jour automatiquement toutes les 15 secondes."));
        message = findViewById(R.id.message);
        vide = findViewById(R.id.vide);
        vide.setText(T.t("Vous n'avez aucun ticket actif. Prenez un rendez-vous pour en obtenir un."));

        findViewById(R.id.btnRetour).setOnClickListener(v -> finish());

        RecyclerView liste = findViewById(R.id.liste);
        liste.setLayoutManager(new LinearLayoutManager(this));
        adapter = new TicketAdapter();
        liste.setAdapter(adapter);
    }

    @Override
    protected void onResume() {
        super.onResume();
        pause.removeCallbacks(rafraichir);
        pause.post(rafraichir);   // charge tout de suite, puis toutes les 15 secondes
    }

    @Override
    protected void onPause() {
        super.onPause();
        pause.removeCallbacks(rafraichir);
    }

    private ApiService api() {
        return ApiClient.get(this);
    }

    private void charger() {
        api().maFileAttente().enqueue(new Callback<List<Modeles.Ticket>>() {
            @Override
            public void onResponse(Call<List<Modeles.Ticket>> call, Response<List<Modeles.Ticket>> r) {
                if (r.isSuccessful() && r.body() != null) {
                    message.setVisibility(View.GONE);
                    adapter.remplacer(r.body());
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
