package com.salamti.mobile;

import com.salamti.mobile.util.T;

import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.salamti.mobile.api.ApiClient;
import com.salamti.mobile.api.ApiService;
import com.salamti.mobile.api.ErreurApi;
import com.salamti.mobile.api.Modeles;
import com.salamti.mobile.util.Nav;
import com.salamti.mobile.util.Ui;

import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * Écran unique pour gérer les services ET les spécialités (même fonctionnement).
 * Le type est passé par l'extra EXTRA_TYPE : "SERVICE" ou "SPECIALITE".
 */
public class ReferentielActivity extends AppCompatActivity {

    public static final String EXTRA_TYPE = "type";

    private boolean estService;
    private String singulier;   // "service" ou "spécialité"
    private String pluriel;     // "services" ou "spécialités"

    private TextView message, vide;
    private ReferentielAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_referentiel);
        Ui.margesSysteme(findViewById(R.id.entete), true, false);
        Ui.iconesStatut(this, true);
        Nav.admin(this, R.id.nav_accueil);

        estService = !"SPECIALITE".equals(getIntent().getStringExtra(EXTRA_TYPE));
        singulier = estService ? "service" : "spécialité";
        pluriel = estService ? "services" : "spécialités";

        ((TextView) findViewById(R.id.titre)).setText(T.t(estService ? "Gestion des services" : "Gestion des spécialités"));
        ((TextView) findViewById(R.id.sousTitre)).setText(estService ? R.string.t_page_aide_service : R.string.t_page_aide_specialite);
        ((TextView) findViewById(R.id.btnNouveau)).setText(T.t(estService ? "+ Ajouter un service" : "+ Ajouter une spécialité"));

        message = findViewById(R.id.message);
        vide = findViewById(R.id.vide);
        vide.setText(T.t(estService ? "Aucun service pour le moment" : "Aucune spécialité pour le moment"));

        findViewById(R.id.btnRetour).setOnClickListener(v -> finish());
        findViewById(R.id.btnNouveau).setOnClickListener(v -> ouvrirDialogue(null));

        RecyclerView liste = findViewById(R.id.liste);
        liste.setLayoutManager(new LinearLayoutManager(this));
        adapter = new ReferentielAdapter(new ReferentielAdapter.Ecouteur() {
            @Override
            public void surModifier(Modeles.ReferentielResponse element) {
                ouvrirDialogue(element);
            }

            @Override
            public void surSupprimer(Modeles.ReferentielResponse element) {
                confirmerSuppression(element);
            }
        });
        liste.setAdapter(adapter);

        charger();
    }

    private ApiService api() {
        return ApiClient.get(this);
    }

    // ---------- Liste ----------
    private void charger() {
        Call<List<Modeles.ReferentielResponse>> appel = estService ? api().services() : api().specialites();
        appel.enqueue(new Callback<List<Modeles.ReferentielResponse>>() {
            @Override
            public void onResponse(Call<List<Modeles.ReferentielResponse>> call,
                                   Response<List<Modeles.ReferentielResponse>> r) {
                if (r.isSuccessful() && r.body() != null) {
                    adapter.remplacer(r.body());
                    vide.setVisibility(r.body().isEmpty() ? View.VISIBLE : View.GONE);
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

    // ---------- Ajout / modification ----------
    /** element == null : ajout ; sinon : modification de cet élément. */
    private void ouvrirDialogue(Modeles.ReferentielResponse element) {
        View v = getLayoutInflater().inflate(R.layout.dialog_nom, null);
        EditText dNom = v.findViewById(R.id.dNom);
        TextView dErreur = v.findViewById(R.id.dErreur);
        if (element != null) {
            dNom.setText(element.nom);
            dNom.setSelection(dNom.getText().length());
        }

        String titre = T.t(element == null ? (estService ? "Nouveau service" : "Nouvelle spécialité") : (estService ? "Modifier le service" : "Modifier la spécialité"));
        AlertDialog dialogue = new AlertDialog.Builder(this)
                .setTitle(titre)
                .setView(v)
                .setNegativeButton(T.t("Annuler"), null)
                .setPositiveButton(element == null ? T.t("Ajouter") : T.t("Enregistrer"), null)
                .create();
        dialogue.show();

        dialogue.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(b -> {
            String nom = dNom.getText().toString().trim();
            if (nom.isEmpty()) {
                dErreur.setText(T.t("Le nom est obligatoire."));
                dErreur.setVisibility(View.VISIBLE);
                return;
            }
            dErreur.setVisibility(View.GONE);

            Modeles.NomRequest req = new Modeles.NomRequest(nom);
            Call<Modeles.ReferentielResponse> appel;
            if (element == null) {
                appel = estService ? api().creerService(req) : api().creerSpecialite(req);
            } else {
                appel = estService ? api().modifierService(element.id, req)
                        : api().modifierSpecialite(element.id, req);
            }

            appel.enqueue(new Callback<Modeles.ReferentielResponse>() {
                @Override
                public void onResponse(Call<Modeles.ReferentielResponse> call,
                                       Response<Modeles.ReferentielResponse> r) {
                    if (r.isSuccessful()) {
                        dialogue.dismiss();
                        afficher(element == null ? T.t("Ajout effectué") : T.t("Modification enregistrée"), true);
                        charger();
                    } else {
                        dErreur.setText(ErreurApi.message(r));
                        dErreur.setVisibility(View.VISIBLE);
                    }
                }

                @Override
                public void onFailure(Call<Modeles.ReferentielResponse> call, Throwable t) {
                    dErreur.setText(ErreurApi.reseau(t));
                    dErreur.setVisibility(View.VISIBLE);
                }
            });
        });
    }

    // ---------- Suppression ----------
    private void confirmerSuppression(Modeles.ReferentielResponse element) {
        if (element.nbMedecins > 0) {
            afficher(T.f("Impossible de supprimer « %s » : %d médecin(s) y sont rattachés.",
                    element.nom, element.nbMedecins), false);
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle(T.t("Supprimer"))
                .setMessage(T.f(estService ? "Supprimer le service « %s » ?" : "Supprimer la spécialité « %s » ?", element.nom))
                .setNegativeButton(T.t("Non"), null)
                .setPositiveButton(T.t("Oui, supprimer"), (d, w) -> supprimer(element))
                .show();
    }

    private void supprimer(Modeles.ReferentielResponse element) {
        Call<Void> appel = estService ? api().supprimerService(element.id) : api().supprimerSpecialite(element.id);
        appel.enqueue(new Callback<Void>() {
            @Override
            public void onResponse(Call<Void> call, Response<Void> r) {
                if (r.isSuccessful()) {
                    afficher(T.t("Suppression effectuée"), true);
                } else {
                    afficher(ErreurApi.message(r), false);
                }
                charger();
            }

            @Override
            public void onFailure(Call<Void> call, Throwable t) {
                afficher(ErreurApi.reseau(t), false);
            }
        });
    }

    // ---------- Message ----------
    private void afficher(String texte, boolean succes) {
        message.setText(texte);
        message.setTextColor(ContextCompat.getColor(this, succes ? R.color.bleu : R.color.rouge));
        message.setVisibility(View.VISIBLE);
    }
}
