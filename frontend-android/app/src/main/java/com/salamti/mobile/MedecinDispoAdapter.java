package com.salamti.mobile;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.salamti.mobile.api.Modeles;
import com.salamti.mobile.util.Format;
import com.salamti.mobile.util.T;

import java.util.ArrayList;
import java.util.List;

/** Liste des médecins qui ont au moins un créneau libre le jour choisi. */
public class MedecinDispoAdapter extends RecyclerView.Adapter<MedecinDispoAdapter.Vh> {

    public interface Ecouteur {
        void surChoisi(Modeles.MedecinDisponible medecin);
    }

    private final List<Modeles.MedecinDisponible> liste = new ArrayList<>();
    private final Ecouteur ecouteur;

    public MedecinDispoAdapter(Ecouteur ecouteur) {
        this.ecouteur = ecouteur;
    }

    public void remplacer(List<Modeles.MedecinDisponible> nouvelle) {
        liste.clear();
        if (nouvelle != null) liste.addAll(nouvelle);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Vh onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Vh(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_medecin_dispo, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Vh h, int position) {
        Modeles.MedecinDisponible m = liste.get(position);
        h.avatar.setText(Format.initiales(m.prenom, m.nom));
        h.nom.setText(T.t("Dr") + " " + m.prenom + " " + m.nom);
        h.details.setText(m.specialite + (m.service == null ? "" : " · " + m.service));
        h.libres.setText(T.f("%d créneaux libres", m.creneauxLibres) + " · " + m.dureeConsultation + " " + T.t("min"));
        h.itemView.setOnClickListener(v -> ecouteur.surChoisi(m));
    }

    @Override
    public int getItemCount() {
        return liste.size();
    }

    static class Vh extends RecyclerView.ViewHolder {
        final TextView avatar, nom, details, libres;

        Vh(@NonNull View v) {
            super(v);
            avatar = v.findViewById(R.id.avatar);
            nom = v.findViewById(R.id.nom);
            details = v.findViewById(R.id.details);
            libres = v.findViewById(R.id.libres);
        }
    }
}
