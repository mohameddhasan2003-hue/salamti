package com.salamti.mobile;

import com.salamti.mobile.util.T;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.chip.ChipGroup;
import com.salamti.mobile.api.ApiClient;
import com.salamti.mobile.api.ErreurApi;
import com.salamti.mobile.api.Modeles;
import com.salamti.mobile.util.Nav;
import com.salamti.mobile.util.Ui;

import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class ComptesActivity extends AppCompatActivity {

    private EditText champRecherche;
    private TextView message, vide;
    private CompteAdapter adapter;

    /** Filtre de rôle envoyé au serveur (null = tous). */
    private String roleFiltre = null;

    private final Handler pause = new Handler(Looper.getMainLooper());
    private Runnable rechercheEnAttente;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_comptes);
        Ui.margesSysteme(findViewById(R.id.entete), true, false);
        Ui.iconesStatut(this, true);
        Nav.admin(this, R.id.nav_accueil);

        champRecherche = findViewById(R.id.champRecherche);
        message = findViewById(R.id.message);
        vide = findViewById(R.id.vide);

        findViewById(R.id.btnRetour).setOnClickListener(v -> finish());
        findViewById(R.id.btnNouveau).setOnClickListener(v -> ouvrirDialogue(null));

        RecyclerView liste = findViewById(R.id.liste);
        liste.setLayoutManager(new LinearLayoutManager(this));
        adapter = new CompteAdapter(new CompteAdapter.Ecouteur() {
            @Override
            public void surChangementActif(Modeles.CompteResponse compte, boolean actif) {
                changerActif(compte, actif);
            }

            @Override
            public void surModifier(Modeles.CompteResponse compte) {
                ouvrirDialogue(compte);
            }

            @Override
            public void surSupprimer(Modeles.CompteResponse compte) {
                confirmerSuppression(compte);
            }
        });
        liste.setAdapter(adapter);

        ChipGroup groupe = findViewById(R.id.groupeRoles);
        groupe.setOnCheckedStateChangeListener((g, ids) -> {
            int id = ids.isEmpty() ? R.id.chipTous : ids.get(0);
            if (id == R.id.chipAdmin) roleFiltre = "ADMINISTRATEUR";
            else if (id == R.id.chipMedecin) roleFiltre = "MEDECIN";
            else if (id == R.id.chipPatient) roleFiltre = "PATIENT";
            else roleFiltre = null;
            charger();
        });
        if ("PATIENT".equals(getIntent().getStringExtra("role"))) groupe.check(R.id.chipPatient);

        // Recherche : on attend 400 ms après la dernière frappe avant d'appeler le serveur.
        champRecherche.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) {}
            @Override
            public void afterTextChanged(Editable s) {
                if (rechercheEnAttente != null) pause.removeCallbacks(rechercheEnAttente);
                rechercheEnAttente = ComptesActivity.this::charger;
                pause.postDelayed(rechercheEnAttente, 400);
            }
        });

        charger();
    }

    // ---------- Liste ----------
    private void charger() {
        String q = champRecherche.getText().toString().trim();
        ApiClient.get(this).comptes(q.isEmpty() ? null : q, roleFiltre)
                .enqueue(new Callback<List<Modeles.CompteResponse>>() {
                    @Override
                    public void onResponse(Call<List<Modeles.CompteResponse>> call,
                                           Response<List<Modeles.CompteResponse>> r) {
                        if (r.isSuccessful() && r.body() != null) {
                            adapter.remplacer(r.body());
                            vide.setVisibility(r.body().isEmpty() ? View.VISIBLE : View.GONE);
                        } else {
                            afficher(ErreurApi.message(r), false);
                        }
                    }

                    @Override
                    public void onFailure(Call<List<Modeles.CompteResponse>> call, Throwable t) {
                        afficher(ErreurApi.reseau(t), false);
                    }
                });
    }

    // ---------- Activer / désactiver ----------
    private void changerActif(Modeles.CompteResponse compte, boolean actif) {
        ApiClient.get(this).changerActif(compte.id, new Modeles.ActifRequest(actif))
                .enqueue(new Callback<Modeles.CompteResponse>() {
                    @Override
                    public void onResponse(Call<Modeles.CompteResponse> call,
                                           Response<Modeles.CompteResponse> r) {
                        if (r.isSuccessful()) {
                            afficher(actif ? T.t("Compte activé") : T.t("Compte désactivé"), true);
                        } else {
                            afficher(ErreurApi.message(r), false);
                        }
                        charger(); // remet l'interrupteur dans l'état réel du serveur
                    }

                    @Override
                    public void onFailure(Call<Modeles.CompteResponse> call, Throwable t) {
                        afficher(ErreurApi.reseau(t), false);
                        charger();
                    }
                });
    }

    // ---------- Création / modification d'un compte administrateur ----------
    /** existant == null : création ; sinon : modification de cet administrateur. */
    private void ouvrirDialogue(Modeles.CompteResponse existant) {
        boolean modification = existant != null;
        View v = getLayoutInflater().inflate(R.layout.dialog_compte, null);
        EditText dNom = v.findViewById(R.id.dNom);
        EditText dPrenom = v.findViewById(R.id.dPrenom);
        EditText dEmail = v.findViewById(R.id.dEmail);
        EditText dMdp = v.findViewById(R.id.dMotDePasse);
        TextView dErreur = v.findViewById(R.id.dErreur);

        if (modification) {
            dNom.setText(existant.nom);
            dPrenom.setText(existant.prenom);
            dEmail.setText(existant.email);
            dMdp.setVisibility(View.GONE); // le mot de passe ne se change pas ici
        }

        AlertDialog dialogue = new AlertDialog.Builder(this)
                .setTitle(modification ? T.t("Modifier l'administrateur") : T.t("Nouvel administrateur"))
                .setView(v)
                .setNegativeButton(T.t("Annuler"), null)
                .setPositiveButton(modification ? T.t("Enregistrer") : T.t("Créer"), null) // clic géré plus bas pour garder la fenêtre ouverte en cas d'erreur
                .create();
        dialogue.show();

        dialogue.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(b -> {
            String nom = dNom.getText().toString().trim();
            String prenom = dPrenom.getText().toString().trim();
            String email = dEmail.getText().toString().trim();
            String mdp = dMdp.getText().toString();

            String erreur = verifier(nom, prenom, email, mdp, !modification);
            if (erreur != null) {
                dErreur.setText(erreur);
                dErreur.setVisibility(View.VISIBLE);
                return;
            }
            dErreur.setVisibility(View.GONE);

            Call<Modeles.CompteResponse> appel = modification
                    ? ApiClient.get(this).modifierCompte(existant.id, new Modeles.CompteModifRequest(nom, prenom, email))
                    : ApiClient.get(this).creerCompte(new Modeles.CompteRequest(nom, prenom, email, mdp, "ADMINISTRATEUR"));
            appel.enqueue(new Callback<Modeles.CompteResponse>() {
                @Override
                public void onResponse(Call<Modeles.CompteResponse> call, Response<Modeles.CompteResponse> r) {
                    if (r.isSuccessful()) {
                        dialogue.dismiss();
                        afficher(modification ? T.t("Administrateur modifié") : T.t("Compte administrateur créé"), true);
                        charger();
                    } else {
                        dErreur.setText(ErreurApi.message(r));
                        dErreur.setVisibility(View.VISIBLE);
                    }
                }

                @Override
                public void onFailure(Call<Modeles.CompteResponse> call, Throwable t) {
                    dErreur.setText(ErreurApi.reseau(t));
                    dErreur.setVisibility(View.VISIBLE);
                }
            });
        });
    }

    // ---------- Suppression d'un compte administrateur ----------
    private void confirmerSuppression(Modeles.CompteResponse compte) {
        String nomComplet = ((compte.prenom == null ? "" : compte.prenom) + " " + (compte.nom == null ? "" : compte.nom)).trim();
        new AlertDialog.Builder(this)
                .setTitle(T.t("Supprimer"))
                .setMessage(T.f("Supprimer l'administrateur « %s » ?", nomComplet))
                .setNegativeButton(T.t("Non"), null)
                .setPositiveButton(T.t("Oui, supprimer"), (d, w) -> supprimer(compte))
                .show();
    }

    private void supprimer(Modeles.CompteResponse compte) {
        ApiClient.get(this).supprimerCompte(compte.id).enqueue(new Callback<Modeles.Message>() {
            @Override
            public void onResponse(Call<Modeles.Message> call, Response<Modeles.Message> r) {
                if (r.isSuccessful()) {
                    afficher(T.t("Administrateur supprimé"), true);
                } else {
                    afficher(ErreurApi.message(r), false);
                }
                charger();
            }

            @Override
            public void onFailure(Call<Modeles.Message> call, Throwable t) {
                afficher(ErreurApi.reseau(t), false);
            }
        });
    }

    /** Retourne le premier message d'erreur, ou null si tout est valide. */
    private static String verifier(String nom, String prenom, String email, String mdp, boolean avecMotDePasse) {
        String lettres = "^[\\p{L}][\\p{L} '\\-]*$";
        if (nom.isEmpty()) return T.t("Le nom est obligatoire.");
        if (!nom.matches(lettres)) return T.t("Le nom ne doit contenir que des lettres.");
        if (prenom.isEmpty()) return T.t("Le prénom est obligatoire.");
        if (!prenom.matches(lettres)) return T.t("Le prénom ne doit contenir que des lettres.");
        if (email.isEmpty()) return T.t("L'email est obligatoire.");
        if (!email.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]{2,}$")) return T.t("Email invalide (il faut un @ et un domaine).");
        if (!avecMotDePasse) return null;
        if (mdp.length() < 8) return T.t("Le mot de passe doit contenir au moins 8 caractères.");
        if (!mdp.matches(".*[A-Za-z].*") || !mdp.matches(".*\\d.*")) return T.t("Le mot de passe doit contenir une lettre et un chiffre.");
        return null;
    }

    // ---------- Message en haut de la liste ----------
    private void afficher(String texte, boolean succes) {
        message.setText(texte);
        message.setTextColor(ContextCompat.getColor(this, succes ? R.color.bleu : R.color.rouge));
        message.setVisibility(View.VISIBLE);
    }
}
