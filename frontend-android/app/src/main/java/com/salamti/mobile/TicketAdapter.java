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

/** Tickets actifs du patient : position dans la file, personnes devant lui, attente estimée. */
public class TicketAdapter extends RecyclerView.Adapter<TicketAdapter.Vh> {

    private final List<Modeles.Ticket> liste = new ArrayList<>();

    public void remplacer(List<Modeles.Ticket> nouvelle) {
        liste.clear();
        if (nouvelle != null) liste.addAll(nouvelle);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Vh onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Vh(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_ticket, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Vh h, int position) {
        Modeles.Ticket t = liste.get(position);
        boolean enCours = "EN_COURS".equals(t.statut);

        h.lblPosition.setText(T.t("Position"));
        h.position.setText(String.valueOf(t.position));
        h.medecin.setText(T.t("Dr") + " " + t.medecin);
        h.quand.setText(Format.dateLongue(t.date) + " · " + Format.heure(t.heureDebut));
        h.numero.setText(T.t("Ticket : ") + t.numero + " · " + Format.statut(t.statut));

        if (enCours) {
            h.devant.setText(T.t("C'est votre tour : consultation en cours"));
            h.attente.setVisibility(View.GONE);
            return;
        }
        if (t.personnesDevant <= 0) {
            h.devant.setText(T.t("Vous êtes le prochain"));
        } else if (t.personnesDevant == 1) {
            h.devant.setText(T.t("1 personne devant vous"));
        } else {
            h.devant.setText(T.f("%d personnes devant vous", t.personnesDevant));
        }
        h.attente.setVisibility(View.VISIBLE);
        h.attente.setText(T.f("Attente estimée : %d min", t.attenteEstimeeMinutes));
    }

    @Override
    public int getItemCount() {
        return liste.size();
    }

    static class Vh extends RecyclerView.ViewHolder {
        final TextView lblPosition, position, medecin, quand, numero, devant, attente;

        Vh(@NonNull View v) {
            super(v);
            lblPosition = v.findViewById(R.id.lblPosition);
            position = v.findViewById(R.id.position);
            medecin = v.findViewById(R.id.medecin);
            quand = v.findViewById(R.id.quand);
            numero = v.findViewById(R.id.numero);
            devant = v.findViewById(R.id.devant);
            attente = v.findViewById(R.id.attente);
        }
    }
}
