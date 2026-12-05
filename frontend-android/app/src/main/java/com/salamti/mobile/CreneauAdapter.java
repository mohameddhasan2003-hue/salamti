package com.salamti.mobile;

import android.view.LayoutInflater;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.salamti.mobile.api.Modeles;
import com.salamti.mobile.util.Format;

import java.util.ArrayList;
import java.util.List;

/** Grille des créneaux libres d'un médecin (un bouton par heure). */
public class CreneauAdapter extends RecyclerView.Adapter<CreneauAdapter.Vh> {

    public interface Ecouteur {
        void surChoisi(Modeles.Creneau creneau);
    }

    private final List<Modeles.Creneau> liste = new ArrayList<>();
    private final Ecouteur ecouteur;

    public CreneauAdapter(Ecouteur ecouteur) {
        this.ecouteur = ecouteur;
    }

    public void remplacer(List<Modeles.Creneau> nouvelle) {
        liste.clear();
        if (nouvelle != null) liste.addAll(nouvelle);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Vh onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Vh((TextView) LayoutInflater.from(parent.getContext()).inflate(R.layout.item_creneau, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Vh h, int position) {
        Modeles.Creneau c = liste.get(position);
        h.heure.setText(Format.heure(c.heureDebut));
        h.heure.setOnClickListener(v -> ecouteur.surChoisi(c));
    }

    @Override
    public int getItemCount() {
        return liste.size();
    }

    static class Vh extends RecyclerView.ViewHolder {
        final TextView heure;

        Vh(@NonNull TextView v) {
            super(v);
            heure = v;
        }
    }
}
