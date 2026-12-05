package com.salamti.mobile;

import com.salamti.mobile.util.T;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.text.InputFilter;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Spinner;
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
import com.salamti.mobile.util.Champ;
import com.salamti.mobile.util.Pays;
import com.salamti.mobile.util.Regles;
import com.salamti.mobile.util.Selecteurs;
import com.salamti.mobile.util.Nav;
import com.salamti.mobile.util.Ui;

import java.util.ArrayList;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class MedecinsActivity extends AppCompatActivity {

    private EditText champRecherche;
    private Spinner filtreSpecialite;
    private TextView message, vide;
    private MedecinAdapter adapter;

    private final List<Modeles.ReferentielResponse> specialites = new ArrayList<>();
    private final List<Modeles.ReferentielResponse> services = new ArrayList<>();
    private boolean filtreInitialise = false;

    private final Handler pause = new Handler(Looper.getMainLooper());
    private Runnable rechercheEnAttente;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_medecins);
        Ui.margesSysteme(findViewById(R.id.entete), true, false);
        Ui.iconesStatut(this, true);
        Nav.admin(this, R.id.nav_accueil);

        champRecherche = findViewById(R.id.champRecherche);
        filtreSpecialite = findViewById(R.id.filtreSpecialite);
        message = findViewById(R.id.message);
        vide = findViewById(R.id.vide);

        findViewById(R.id.btnRetour).setOnClickListener(v -> finish());
        findViewById(R.id.btnNouveau).setOnClickListener(v -> ouvrirDialogue(null));

        RecyclerView liste = findViewById(R.id.liste);
        liste.setLayoutManager(new LinearLayoutManager(this));
        adapter = new MedecinAdapter(new MedecinAdapter.Ecouteur() {
            @Override public void surModifier(Modeles.MedecinResponse m) { ouvrirDialogue(m); }
            @Override public void surSupprimer(Modeles.MedecinResponse m) { confirmerSuppression(m); }
        });
        liste.setAdapter(adapter);

        champRecherche.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) {}
            @Override
            public void afterTextChanged(Editable s) {
                if (rechercheEnAttente != null) pause.removeCallbacks(rechercheEnAttente);
                rechercheEnAttente = MedecinsActivity.this::charger;
                pause.postDelayed(rechercheEnAttente, 400);
            }
        });

        chargerReferentiels();
    }

    private ApiService api() {
        return ApiClient.get(this);
    }

    // ---------- Spécialités et services (pour le filtre et le formulaire) ----------
    private void chargerReferentiels() {
        api().specialites().enqueue(new Callback<List<Modeles.ReferentielResponse>>() {
            @Override
            public void onResponse(Call<List<Modeles.ReferentielResponse>> call,
                                   Response<List<Modeles.ReferentielResponse>> r) {
                if (r.isSuccessful() && r.body() != null) {
                    specialites.clear();
                    specialites.addAll(r.body());
                }
                initialiserFiltre();
            }

            @Override
            public void onFailure(Call<List<Modeles.ReferentielResponse>> call, Throwable t) {
                afficher(ErreurApi.reseau(t), false);
                initialiserFiltre();
            }
        });
        api().services().enqueue(new Callback<List<Modeles.ReferentielResponse>>() {
            @Override
            public void onResponse(Call<List<Modeles.ReferentielResponse>> call,
                                   Response<List<Modeles.ReferentielResponse>> r) {
                if (r.isSuccessful() && r.body() != null) {
                    services.clear();
                    services.addAll(r.body());
                }
            }

            @Override
            public void onFailure(Call<List<Modeles.ReferentielResponse>> call, Throwable t) {
            }
        });
    }

    private void initialiserFiltre() {
        List<String> noms = new ArrayList<>();
        noms.add(T.t("Toutes les spécialités"));
        for (Modeles.ReferentielResponse s : specialites) noms.add(s.nom);
        filtreSpecialite.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, noms));
        filtreSpecialite.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> p, View v, int pos, long id) {
                charger();
            }

            @Override
            public void onNothingSelected(AdapterView<?> p) {
            }
        });
        filtreInitialise = true;
        charger();
    }

    // ---------- Liste ----------
    private void charger() {
        if (!filtreInitialise) return;
        String q = champRecherche.getText().toString().trim();
        int pos = filtreSpecialite.getSelectedItemPosition();
        Long specId = pos > 0 && pos <= specialites.size() ? Long.valueOf(specialites.get(pos - 1).id) : null;
        api().medecins(q.isEmpty() ? null : q, specId)
                .enqueue(new Callback<List<Modeles.MedecinResponse>>() {
                    @Override
                    public void onResponse(Call<List<Modeles.MedecinResponse>> call,
                                           Response<List<Modeles.MedecinResponse>> r) {
                        if (r.isSuccessful() && r.body() != null) {
                            adapter.remplacer(r.body());
                            vide.setVisibility(r.body().isEmpty() ? View.VISIBLE : View.GONE);
                        } else {
                            afficher(ErreurApi.message(r), false);
                        }
                    }

                    @Override
                    public void onFailure(Call<List<Modeles.MedecinResponse>> call, Throwable t) {
                        afficher(ErreurApi.reseau(t), false);
                    }
                });
    }

    // ---------- Ajout / modification ----------
    private void ouvrirDialogue(Modeles.MedecinResponse m) {
        if (specialites.isEmpty() || services.isEmpty()) {
            afficher(T.t("Créez d'abord au moins une spécialité et un service."), false);
            return;
        }
        View v = getLayoutInflater().inflate(R.layout.dialog_medecin, null);
        EditText dNom = v.findViewById(R.id.dNom);
        EditText dPrenom = v.findViewById(R.id.dPrenom);
        EditText dEmail = v.findViewById(R.id.dEmail);
        EditText dTel = v.findViewById(R.id.dTelephone);
        EditText dMdp = v.findViewById(R.id.dMotDePasse);
        EditText dDuree = v.findViewById(R.id.dDuree);
        Spinner dSpec = v.findViewById(R.id.dSpecialite);
        Spinner dServ = v.findViewById(R.id.dService);
        TextView dErreur = v.findViewById(R.id.dErreur);

        // Filtres de saisie : lettres pour les noms, chiffres pour le téléphone et la durée.
        dNom.setFilters(new InputFilter[]{Regles.LETTRES, new InputFilter.LengthFilter(50)});
        dPrenom.setFilters(new InputFilter[]{Regles.LETTRES, new InputFilter.LengthFilter(50)});
        dTel.setFilters(new InputFilter[]{Regles.CHIFFRES, new InputFilter.LengthFilter(16)});
        Ui.brancherOeil(dMdp, (ImageView) v.findViewById(R.id.dOeil));

        // Pays choisi pour l'indicatif du téléphone (Tunisie par défaut).
        final Pays[] pays = {Pays.TUNISIE};
        TextView dIndicatif = v.findViewById(R.id.dIndicatif);
        dIndicatif.setText(pays[0].etiquette() + " ▾");

        Champ vTel = new Champ(dTel, v.findViewById(R.id.dBoiteTel),
                (TextView) v.findViewById(R.id.dErrTel), t -> Regles.telephone(t, pays[0]));
        dIndicatif.setOnClickListener(x -> Selecteurs.pays(this, p -> {
            pays[0] = p;
            dIndicatif.setText(p.etiquette() + " ▾");
            if (!dTel.getText().toString().trim().isEmpty()) vTel.valider();
        }));

        final boolean ajout = (m == null);
        Champ[] champs = {
                new Champ(dNom, dNom, (TextView) v.findViewById(R.id.dErrNom), t -> Regles.nom(t, "nom")),
                new Champ(dPrenom, dPrenom, (TextView) v.findViewById(R.id.dErrPrenom), t -> Regles.nom(t, "prénom")),
                new Champ(dEmail, dEmail, (TextView) v.findViewById(R.id.dErrEmail), Regles::email),
                vTel,
                // À la modification, un mot de passe vide veut dire « inchangé ».
                new Champ(dMdp, v.findViewById(R.id.dBoiteMdp), (TextView) v.findViewById(R.id.dErrMdp),
                        t -> (!ajout && t.isEmpty()) ? null : Regles.motDePasse(t)),
                new Champ(dDuree, dDuree, (TextView) v.findViewById(R.id.dErrDuree), t -> {
                    String c = t.trim();
                    if (c.isEmpty()) return T.t("La durée est obligatoire.");
                    int d = Integer.parseInt(c);
                    if (d < 5) return T.t("La durée doit être d'au moins 5 minutes.");
                    if (d > 240) return T.t("La durée ne peut pas dépasser 240 minutes.");
                    return null;
                })
        };

        List<String> nomsSpec = new ArrayList<>();
        for (Modeles.ReferentielResponse s : specialites) nomsSpec.add(s.nom);
        List<String> nomsServ = new ArrayList<>();
        for (Modeles.ReferentielResponse s : services) nomsServ.add(s.nom);
        dSpec.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, nomsSpec));
        dServ.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, nomsServ));

        if (m != null) {
            dNom.setText(m.nom);
            dPrenom.setText(m.prenom);
            dEmail.setText(m.email);
            // Sépare l'indicatif (+216…) du numéro pour afficher le bon pays.
            String tel0 = m.telephone == null ? "" : m.telephone.trim();
            Pays trouve = null;
            for (Pays p : Pays.LISTE) {
                if (tel0.startsWith(p.indicatif) && (trouve == null || p.indicatif.length() > trouve.indicatif.length())) trouve = p;
            }
            if (trouve != null) {
                pays[0] = trouve;
                dIndicatif.setText(trouve.etiquette() + " ▾");
                tel0 = tel0.substring(trouve.indicatif.length());
            }
            dTel.setText(tel0);
            dDuree.setText(String.valueOf(m.dureeConsultation));
            dMdp.setHint(T.t("Nouveau mot de passe (vide = inchangé)"));
            for (int i = 0; i < specialites.size(); i++)
                if (specialites.get(i).id == m.specialiteId) dSpec.setSelection(i);
            for (int i = 0; i < services.size(); i++)
                if (services.get(i).id == m.serviceId) dServ.setSelection(i);
        } else {
            dDuree.setText("30");
        }

        AlertDialog dialogue = new AlertDialog.Builder(this)
                .setTitle(m == null ? T.t("Nouveau médecin") : T.t("Modifier le médecin"))
                .setView(v)
                .setNegativeButton(T.t("Annuler"), null)
                .setPositiveButton(m == null ? T.t("Ajouter") : T.t("Enregistrer"), null)
                .create();
        dialogue.show();

        dialogue.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(b -> {
            Champ premier = null;
            for (Champ c : champs) {
                if (!c.valider() && premier == null) premier = c;
            }
            if (premier != null) {
                premier.focaliser();
                return;
            }
            dErreur.setVisibility(View.GONE);

            String nom = dNom.getText().toString().trim();
            String prenom = dPrenom.getText().toString().trim();
            String email = dEmail.getText().toString().trim().toLowerCase();
            String tel = pays[0].indicatif + Regles.chiffresNational(dTel.getText().toString(), pays[0]);
            String mdp = dMdp.getText().toString();
            String dureeTxt = dDuree.getText().toString().trim();

            Modeles.MedecinRequest req = new Modeles.MedecinRequest();
            req.nom = nom;
            req.prenom = prenom;
            req.email = email;
            req.telephone = tel;
            req.motDePasse = mdp.isEmpty() ? null : mdp;
            req.specialiteId = specialites.get(dSpec.getSelectedItemPosition()).id;
            req.serviceId = services.get(dServ.getSelectedItemPosition()).id;
            req.dureeConsultation = Integer.parseInt(dureeTxt);

            Call<Modeles.MedecinResponse> appel = m == null ? api().creerMedecin(req) : api().modifierMedecin(m.id, req);
            appel.enqueue(new Callback<Modeles.MedecinResponse>() {
                @Override
                public void onResponse(Call<Modeles.MedecinResponse> call, Response<Modeles.MedecinResponse> r) {
                    if (r.isSuccessful()) {
                        dialogue.dismiss();
                        afficher(m == null ? T.t("Médecin ajouté") : T.t("Modification enregistrée"), true);
                        chargerReferentiels();
                    } else {
                        dErreur.setText(ErreurApi.message(r));
                        dErreur.setVisibility(View.VISIBLE);
                    }
                }

                @Override
                public void onFailure(Call<Modeles.MedecinResponse> call, Throwable t) {
                    dErreur.setText(ErreurApi.reseau(t));
                    dErreur.setVisibility(View.VISIBLE);
                }
            });
        });
    }

    // ---------- Suppression ----------
    private void confirmerSuppression(Modeles.MedecinResponse m) {
        new AlertDialog.Builder(this)
                .setTitle(T.t("Supprimer"))
                .setMessage(T.f("Supprimer le Dr %s %s ?", m.prenom, m.nom))
                .setNegativeButton(T.t("Non"), null)
                .setPositiveButton(T.t("Oui, supprimer"), (d, w) ->
                        api().supprimerMedecin(m.id).enqueue(new Callback<Modeles.Message>() {
                            @Override
                            public void onResponse(Call<Modeles.Message> call, Response<Modeles.Message> r) {
                                if (r.isSuccessful()) afficher(T.t("Médecin supprimé"), true);
                                else afficher(ErreurApi.message(r), false);
                                charger();
                            }

                            @Override
                            public void onFailure(Call<Modeles.Message> call, Throwable t) {
                                afficher(ErreurApi.reseau(t), false);
                            }
                        }))
                .show();
    }

    private void afficher(String texte, boolean succes) {
        message.setText(texte);
        message.setTextColor(ContextCompat.getColor(this, succes ? R.color.bleu : R.color.rouge));
        message.setVisibility(View.VISIBLE);
    }
}
