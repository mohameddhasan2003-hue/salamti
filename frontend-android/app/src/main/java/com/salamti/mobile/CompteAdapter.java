package com.salamti.mobile;

import com.salamti.mobile.util.T;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.widget.SwitchCompat;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.salamti.mobile.api.Modeles;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class CompteAdapter extends RecyclerView.Adapter<CompteAdapter.Vh> {

    public interface Ecouteur {
        void surChangementActif(Modeles.CompteResponse compte, boolean actif);
        void surModifier(Modeles.CompteResponse compte);
        void surSupprimer(Modeles.CompteResponse compte);
    }

    private final List<Modeles.CompteResponse> liste = new ArrayList<>();
    private final Ecouteur ecouteur;

    public CompteAdapter(Ecouteur ecouteur) {
        this.ecouteur = ecouteur;
    }

    public void remplacer(List<Modeles.CompteResponse> nouvelle) {
        liste.clear();
        if (nouvelle != null) {
            liste.addAll(nouvelle);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Vh onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_compte, parent, false);
        return new Vh(v);
    }

    @Override
    public void onBindViewHolder(@NonNull Vh h, int position) {
        Modeles.CompteResponse c = liste.get(position);

        String prenom = c.prenom == null ? "" : c.prenom;
        String nom = c.nom == null ? "" : c.nom;
        String initiales = ((prenom.isEmpty() ? "" : prenom.substring(0, 1))
                + (nom.isEmpty() ? "" : nom.substring(0, 1))).toUpperCase(Locale.ROOT);
        h.avatar.setText(initiales.isEmpty() ? "?" : initiales);
        h.nom.setText((prenom + " " + nom).trim());
        h.email.setText(c.email);

        String role = libelleRole(c.role);
        if (c.actif) {
            h.role.setText(role);
            h.role.setTextColor(ContextCompat.getColor(h.itemView.getContext(), R.color.bleu));
        } else {
            h.role.setText(role + T.t(" · Désactivé"));
            h.role.setTextColor(ContextCompat.getColor(h.itemView.getContext(), R.color.rouge));
        }

        // Modifier / Supprimer : seulement pour les administrateurs (les médecins ont leur propre écran).
        boolean estAdmin = "ADMINISTRATEUR".equals(c.role);
        h.actionsAdmin.setVisibility(estAdmin ? View.VISIBLE : View.GONE);
        h.btnModifier.setOnClickListener(v -> ecouteur.surModifier(c));
        h.btnSupprimer.setOnClickListener(v -> ecouteur.surSupprimer(c));

        // On retire l'écouteur avant de positionner l'interrupteur, pour ne pas déclencher d'appel.
        h.interrupteur.setOnCheckedChangeListener(null);
        h.interrupteur.setChecked(c.actif);
        h.interrupteur.setOnCheckedChangeListener((bouton, coche) -> {
            if (coche != c.actif) {
                ecouteur.surChangementActif(c, coche);
            }
        });
    }

    @Override
    public int getItemCount() {
        return liste.size();
    }

    private static String libelleRole(String role) {
        if ("ADMINISTRATEUR".equals(role) || "MEDECIN".equals(role) || "PATIENT".equals(role)) return T.role(role);
        return role == null ? "" : role;
    }

    static class Vh extends RecyclerView.ViewHolder {
        final TextView avatar, nom, email, role, btnModifier, btnSupprimer;
        final View actionsAdmin;
        final SwitchCompat interrupteur;

        Vh(@NonNull View v) {
            super(v);
            avatar = v.findViewById(R.id.avatar);
            nom = v.findViewById(R.id.nom);
            email = v.findViewById(R.id.email);
            role = v.findViewById(R.id.role);
            actionsAdmin = v.findViewById(R.id.actionsAdmin);
            btnModifier = v.findViewById(R.id.btnModifier);
            btnSupprimer = v.findViewById(R.id.btnSupprimer);
            interrupteur = v.findViewById(R.id.interrupteur);
        }
    }
}
