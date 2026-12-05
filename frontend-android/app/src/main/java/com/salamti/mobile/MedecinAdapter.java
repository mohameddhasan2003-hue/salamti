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

public class MedecinAdapter extends RecyclerView.Adapter<MedecinAdapter.Vh> {

    public interface Ecouteur {
        void surModifier(Modeles.MedecinResponse m);
        void surSupprimer(Modeles.MedecinResponse m);
    }

    private final List<Modeles.MedecinResponse> liste = new ArrayList<>();
    private final Ecouteur ecouteur;

    public MedecinAdapter(Ecouteur ecouteur) {
        this.ecouteur = ecouteur;
    }

    public void remplacer(List<Modeles.MedecinResponse> nouvelle) {
        liste.clear();
        if (nouvelle != null) liste.addAll(nouvelle);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Vh onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Vh(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_medecin, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Vh h, int position) {
        Modeles.MedecinResponse m = liste.get(position);
        h.nom.setText(T.t("Dr") + " " + m.prenom + " " + m.nom);
        h.details.setText(m.specialite + " · " + m.service + " · " + m.dureeConsultation + " " + T.t("min"));
        h.contact.setText(m.email + (m.telephone == null || m.telephone.isEmpty() ? "" : " · " + m.telephone));
        h.btnModifier.setOnClickListener(v -> ecouteur.surModifier(m));
        h.btnSupprimer.setOnClickListener(v -> ecouteur.surSupprimer(m));
    }

    @Override
    public int getItemCount() {
        return liste.size();
    }

    static class Vh extends RecyclerView.ViewHolder {
        final TextView nom, details, contact, btnModifier, btnSupprimer;

        Vh(@NonNull View v) {
            super(v);
            nom = v.findViewById(R.id.nom);
            details = v.findViewById(R.id.details);
            contact = v.findViewById(R.id.contact);
            btnModifier = v.findViewById(R.id.btnModifier);
            btnSupprimer = v.findViewById(R.id.btnSupprimer);
        }
    }
}
