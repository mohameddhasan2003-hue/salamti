package com.salamti.mobile;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.salamti.mobile.api.Modeles;
import com.salamti.mobile.util.Format;
import com.salamti.mobile.util.T;

import java.util.ArrayList;
import java.util.List;

/** Rendez-vous d'un jour, tous médecins confondus (vue administrateur, lecture seule). */
public class RdvJourAdapter extends RecyclerView.Adapter<RdvJourAdapter.Vh> {

    private final List<Modeles.RendezVous> liste = new ArrayList<>();

    public void remplacer(List<Modeles.RendezVous> nouvelle) {
        liste.clear();
        if (nouvelle != null) liste.addAll(nouvelle);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Vh onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Vh(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_rdv_jour, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Vh h, int position) {
        Modeles.RendezVous r = liste.get(position);
        h.heureDebut.setText(Format.heure(r.heureDebut));
        h.heureFin.setText(Format.heure(r.heureFin));
        h.patient.setText(r.patient);
        h.medecin.setText(T.t("Dr") + " " + r.medecin + " · " + r.specialite);
        StringBuilder sb = new StringBuilder();
        if (r.ticketNumero != null) sb.append(T.t("Ticket : ")).append(r.ticketNumero);
        if (r.motif != null && !r.motif.trim().isEmpty()) {
            if (sb.length() > 0) sb.append("  ·  ");
            sb.append(r.motif);
        }
        h.detail.setText(sb.toString());
        h.detail.setVisibility(sb.length() == 0 ? View.GONE : View.VISIBLE);

        h.statut.setText(Format.statut(r.statut));
        int fond, texte;
        if ("TERMINE".equals(r.statut)) {
            fond = R.drawable.fond_badge_vert;
            texte = R.color.vert;
        } else if ("ANNULE".equals(r.statut)) {
            fond = R.drawable.fond_badge_rouge;
            texte = R.color.rouge;
        } else {
            fond = R.drawable.fond_badge;
            texte = R.color.bleu;
        }
        h.statut.setBackgroundResource(fond);
        h.statut.setTextColor(ContextCompat.getColor(h.itemView.getContext(), texte));
    }

    @Override
    public int getItemCount() {
        return liste.size();
    }

    static class Vh extends RecyclerView.ViewHolder {
        final TextView heureDebut, heureFin, patient, medecin, detail, statut;

        Vh(View v) {
            super(v);
            heureDebut = v.findViewById(R.id.heureDebut);
            heureFin = v.findViewById(R.id.heureFin);
            patient = v.findViewById(R.id.patient);
            medecin = v.findViewById(R.id.medecin);
            detail = v.findViewById(R.id.detail);
            statut = v.findViewById(R.id.statut);
        }
    }
}
