package com.salamti.mobile;

import com.salamti.mobile.util.Langue;
import com.salamti.mobile.util.T;

import android.app.DatePickerDialog;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.google.android.material.button.MaterialButton;
import com.salamti.mobile.api.ApiClient;
import com.salamti.mobile.api.ErreurApi;
import com.salamti.mobile.api.Modeles;
import com.salamti.mobile.util.SessionManager;
import com.salamti.mobile.util.Ui;

import java.util.Locale;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class ProfilActivity extends AppCompatActivity {

    private TextView avatar, nomComplet, roleTexte, messageInfos, messageMdp;
    private EditText champEmail, champPrenom, champNom, champTelephone, champDate, champAllergies;
    private EditText champAncien, champNouveau;
    private View blocPatient;
    private MaterialButton btnEnregistrer, btnMdp;
    private SessionManager session;

    /** Date de naissance au format serveur AAAA-MM-JJ (vide si non renseignée). */
    private String dateIso = "";
    /** Photo actuelle, renvoyée telle quelle au serveur pour ne pas l'effacer. */
    private String photoActuelle = null;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profil);
        Ui.margesSysteme(findViewById(R.id.entete), true, false);
        Ui.margesSysteme(findViewById(R.id.corps), false, true);
        Ui.iconesStatut(this, true);
        Langue.brancher(this, findViewById(R.id.langue));

        session = new SessionManager(this);

        avatar = findViewById(R.id.avatar);
        nomComplet = findViewById(R.id.nomComplet);
        roleTexte = findViewById(R.id.roleTexte);
        messageInfos = findViewById(R.id.messageInfos);
        messageMdp = findViewById(R.id.messageMdp);
        champEmail = findViewById(R.id.champEmail);
        champPrenom = findViewById(R.id.champPrenom);
        champNom = findViewById(R.id.champNom);
        champTelephone = findViewById(R.id.champTelephone);
        champDate = findViewById(R.id.champDate);
        champAllergies = findViewById(R.id.champAllergies);
        champAncien = findViewById(R.id.champAncien);
        champNouveau = findViewById(R.id.champNouveau);
        blocPatient = findViewById(R.id.blocPatient);
        btnEnregistrer = findViewById(R.id.btnEnregistrer);
        btnMdp = findViewById(R.id.btnMdp);

        Ui.brancherOeil(champAncien, (ImageView) findViewById(R.id.oeilAncien));
        Ui.brancherOeil(champNouveau, (ImageView) findViewById(R.id.oeilNouveau));

        findViewById(R.id.btnRetour).setOnClickListener(v -> finish());
        champDate.setOnClickListener(v -> choisirDate());
        btnEnregistrer.setOnClickListener(v -> enregistrer());
        btnMdp.setOnClickListener(v -> changerMotDePasse());
        findViewById(R.id.btnDeconnexion).setOnClickListener(v -> {
            session.fermer();
            Intent i = new Intent(this, AccueilActivity.class);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(i);
        });

        charger();
    }

    // ---------- Chargement du profil ----------
    private void charger() {
        ApiClient.get(this).monProfil().enqueue(new Callback<Modeles.ProfilResponse>() {
            @Override
            public void onResponse(Call<Modeles.ProfilResponse> call, Response<Modeles.ProfilResponse> r) {
                if (r.isSuccessful() && r.body() != null) {
                    remplir(r.body());
                } else {
                    afficher(messageInfos, ErreurApi.message(r), false);
                }
            }

            @Override
            public void onFailure(Call<Modeles.ProfilResponse> call, Throwable t) {
                afficher(messageInfos, ErreurApi.reseau(t), false);
            }
        });
    }

    private void remplir(Modeles.ProfilResponse p) {
        photoActuelle = p.photo;

        String prenom = p.prenom == null ? "" : p.prenom;
        String nom = p.nom == null ? "" : p.nom;
        String initiales = ((prenom.isEmpty() ? "" : prenom.substring(0, 1))
                + (nom.isEmpty() ? "" : nom.substring(0, 1))).toUpperCase(Locale.ROOT);
        avatar.setText(initiales.isEmpty() ? "?" : initiales);
        nomComplet.setText((prenom + " " + nom).trim());
        roleTexte.setText(libelleRole(p.role));

        champEmail.setText(p.email);
        champPrenom.setText(prenom);
        champNom.setText(nom);
        champTelephone.setText(p.telephone == null ? "" : p.telephone);

        if ("PATIENT".equals(p.role)) {
            blocPatient.setVisibility(View.VISIBLE);
            if (p.dateNaissance != null && !p.dateNaissance.isEmpty()) {
                dateIso = p.dateNaissance;
                champDate.setText(formatFrancais(p.dateNaissance));
            }
            champAllergies.setText(p.allergies == null ? "" : p.allergies);
        }
    }

    private String libelleRole(String role) {
        return T.role(role);
    }

    /** 2002-03-12 -> 12/03/2002 */
    private String formatFrancais(String iso) {
        String[] d = iso.split("-");
        return d.length == 3 ? d[2] + "/" + d[1] + "/" + d[0] : iso;
    }

    // ---------- Date de naissance ----------
    private void choisirDate() {
        int annee = 2000, mois = 0, jour = 1;
        String[] d = dateIso.split("-");
        if (d.length == 3) {
            try {
                annee = Integer.parseInt(d[0]);
                mois = Integer.parseInt(d[1]) - 1;
                jour = Integer.parseInt(d[2]);
            } catch (NumberFormatException ignore) {
                // on garde la date par défaut
            }
        }
        DatePickerDialog dialogue = new DatePickerDialog(this, (vue, a, m, j) -> {
            dateIso = String.format(Locale.US, "%04d-%02d-%02d", a, m + 1, j);
            champDate.setText(String.format(Locale.FRANCE, "%02d/%02d/%04d", j, m + 1, a));
        }, annee, mois, jour);
        dialogue.getDatePicker().setMaxDate(System.currentTimeMillis());
        dialogue.show();
    }

    // ---------- Enregistrer les informations ----------
    private void enregistrer() {
        String prenom = champPrenom.getText().toString().trim();
        String nom = champNom.getText().toString().trim();
        String telephone = champTelephone.getText().toString().trim();
        String allergies = champAllergies.getText().toString().trim();

        if (prenom.isEmpty() || nom.isEmpty()) {
            afficher(messageInfos, T.t("Le prénom et le nom sont obligatoires."), false);
            return;
        }

        Modeles.ProfilUpdateRequest requete = new Modeles.ProfilUpdateRequest();
        requete.nom = nom;
        requete.prenom = prenom;
        requete.telephone = telephone.isEmpty() ? null : telephone;
        requete.photo = photoActuelle;
        requete.dateNaissance = dateIso.isEmpty() ? null : dateIso;
        requete.allergies = allergies.isEmpty() ? null : allergies;

        messageInfos.setVisibility(View.GONE);
        btnEnregistrer.setEnabled(false);
        btnEnregistrer.setText(T.t("Enregistrement…"));

        ApiClient.get(this).modifierProfil(requete).enqueue(new Callback<Modeles.ProfilResponse>() {
            @Override
            public void onResponse(Call<Modeles.ProfilResponse> call, Response<Modeles.ProfilResponse> r) {
                btnEnregistrer.setEnabled(true);
                btnEnregistrer.setText(T.t("Enregistrer"));
                if (r.isSuccessful() && r.body() != null) {
                    session.majIdentite(r.body().nom, r.body().prenom);
                    remplir(r.body());
                    afficher(messageInfos, T.t("Profil mis à jour."), true);
                } else {
                    afficher(messageInfos, ErreurApi.message(r), false);
                }
            }

            @Override
            public void onFailure(Call<Modeles.ProfilResponse> call, Throwable t) {
                btnEnregistrer.setEnabled(true);
                btnEnregistrer.setText(T.t("Enregistrer"));
                afficher(messageInfos, ErreurApi.reseau(t), false);
            }
        });
    }

    // ---------- Changer le mot de passe ----------
    private void changerMotDePasse() {
        String ancien = champAncien.getText().toString();
        String nouveau = champNouveau.getText().toString();

        if (ancien.isEmpty() || nouveau.isEmpty()) {
            afficher(messageMdp, T.t("Saisissez l'ancien et le nouveau mot de passe."), false);
            return;
        }
        if (nouveau.length() < 8) {
            afficher(messageMdp, T.t("Le nouveau mot de passe doit contenir au moins 8 caractères."), false);
            return;
        }

        messageMdp.setVisibility(View.GONE);
        btnMdp.setEnabled(false);
        btnMdp.setText(T.t("Modification…"));

        ApiClient.get(this).changerMotDePasse(new Modeles.MotDePasseRequest(ancien, nouveau))
                .enqueue(new Callback<Modeles.Message>() {
                    @Override
                    public void onResponse(Call<Modeles.Message> call, Response<Modeles.Message> r) {
                        btnMdp.setEnabled(true);
                        btnMdp.setText(T.t("Modifier le mot de passe"));
                        if (r.isSuccessful()) {
                            champAncien.setText("");
                            champNouveau.setText("");
                            afficher(messageMdp, T.t("Mot de passe modifié."), true);
                        } else {
                            afficher(messageMdp, ErreurApi.message(r), false);
                        }
                    }

                    @Override
                    public void onFailure(Call<Modeles.Message> call, Throwable t) {
                        btnMdp.setEnabled(true);
                        btnMdp.setText(T.t("Modifier le mot de passe"));
                        afficher(messageMdp, ErreurApi.reseau(t), false);
                    }
                });
    }

    private void afficher(TextView vue, String texte, boolean succes) {
        vue.setText(texte);
        vue.setTextColor(ContextCompat.getColor(this, succes ? R.color.bleu : R.color.rouge));
        vue.setVisibility(View.VISIBLE);
    }
}