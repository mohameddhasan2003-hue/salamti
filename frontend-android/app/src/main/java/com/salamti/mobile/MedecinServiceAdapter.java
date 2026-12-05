package com.salamti.mobile;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.salamti.mobile.api.Modeles;
import com.salamti.mobile.util.T;

import java.util.ArrayList;
import java.util.List;

/** Médecins en service aujourd'hui : horaires, état et charge du jour. */
public class MedecinServiceAdapter extends RecyclerView.Adapter<MedecinServiceAdapter.Vh> {

    private final List<Modeles.MedecinService> liste = new ArrayList<>();

    public void remplacer(List<Modeles.MedecinService> nouvelle) {
        liste.clear();
        if (nouvelle != null) liste.addAll(nouvelle);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Vh onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Vh(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_medecin_service, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Vh h, int position) {
        Modeles.MedecinService m = liste.get(position);
        String[] mots = m.nom == null ? new String[0] : m.nom.trim().split("\\s+");
        String ini = mots.length == 0 ? "?" : mots[0].substring(0, 1)
                + (mots.length > 1 ? mots[mots.length - 1].substring(0, 1) : "");
        h.initiales.setText(ini.toUpperCase());
        h.nom.setText(T.t("Dr") + " " + m.nom);
        h.specialite.setText(m.specialite + " · " + m.service);

        boolean enConsultation = "EN_CONSULTATION".equals(m.statut);
        h.statut.setText(T.t(enConsultation ? "En consultation" : "Disponible"));
        h.statut.setBackgroundResource(enConsultation ? R.drawable.fond_badge_vert : R.drawable.fond_badge);
        h.statut.setTextColor(ContextCompat.getColor(h.itemView.getContext(),
                enConsultation ? R.color.vert : R.color.bleu));

        StringBuilder sb = new StringBuilder();
        if (m.horaires != null) {
            for (String hh : m.horaires) {
                if (sb.length() > 0) sb.append("  ·  ");
                sb.append(hh);
            }
        }
        h.horaires.setText(T.t("Horaires : ") + sb);

        if (enConsultation && m.patientEnCours != null) {
            h.enCours.setText(T.t("Reçoit : ") + m.patientEnCours);
            h.enCours.setVisibility(View.VISIBLE);
        } else {
            h.enCours.setVisibility(View.GONE);
        }
        h.charge.setText(T.f("%d en attente · %d terminés · %d rendez-vous", m.enAttente, m.termines, m.rendezVousTotal));
    }

    @Override
    public int getItemCount() {
        return liste.size();
    }

    static class Vh extends RecyclerView.ViewHolder {
        final TextView initiales, nom, specialite, statut, horaires, enCours, charge;

        Vh(View v) {
            super(v);
            initiales = v.findViewById(R.id.initiales);
            nom = v.findViewById(R.id.nom);
            specialite = v.findViewById(R.id.specialite);
            statut = v.findViewById(R.id.statut);
            horaires = v.findViewById(R.id.horaires);
            enCours = v.findViewById(R.id.enCours);
            charge = v.findViewById(R.id.charge);
        }
    }
}
