package com.salamti.mobile;

import com.salamti.mobile.util.T;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.salamti.mobile.api.Modeles;

import java.util.ArrayList;
import java.util.List;

/** Liste simple (nom + nombre de médecins) utilisée pour les services et les spécialités. */
public class ReferentielAdapter extends RecyclerView.Adapter<ReferentielAdapter.Vh> {

    public interface Ecouteur {
        void surModifier(Modeles.ReferentielResponse element);
        void surSupprimer(Modeles.ReferentielResponse element);
    }

    private final List<Modeles.ReferentielResponse> liste = new ArrayList<>();
    private final Ecouteur ecouteur;

    public ReferentielAdapter(Ecouteur ecouteur) {
        this.ecouteur = ecouteur;
    }

    public void remplacer(List<Modeles.ReferentielResponse> nouvelle) {
        liste.clear();
        if (nouvelle != null) {
            liste.addAll(nouvelle);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Vh onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_referentiel, parent, false);
        return new Vh(v);
    }

    @Override
    public void onBindViewHolder(@NonNull Vh h, int position) {
        Modeles.ReferentielResponse e = liste.get(position);
        h.nom.setText(e.nom);
        h.nbMedecins.setText(e.nbMedecins == 0 ? T.t("Aucun médecin")
                : e.nbMedecins == 1 ? T.t("1 médecin") : T.f("%d médecins", e.nbMedecins));
        h.btnModifier.setOnClickListener(v -> ecouteur.surModifier(e));
        h.btnSupprimer.setOnClickListener(v -> ecouteur.surSupprimer(e));
    }

    @Override
    public int getItemCount() {
        return liste.size();
    }

    static class Vh extends RecyclerView.ViewHolder {
        final TextView nom, nbMedecins, btnModifier, btnSupprimer;

        Vh(@NonNull View v) {
            super(v);
            nom = v.findViewById(R.id.nom);
            nbMedecins = v.findViewById(R.id.nbMedecins);
            btnModifier = v.findViewById(R.id.btnModifier);
            btnSupprimer = v.findViewById(R.id.btnSupprimer);
        }
    }
}
