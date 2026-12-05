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

/** File d'attente vue par l'administrateur (lecture seule). */
public class TicketAdminAdapter extends RecyclerView.Adapter<TicketAdminAdapter.Vh> {

    private final List<Modeles.Ticket> liste = new ArrayList<>();

    public void remplacer(List<Modeles.Ticket> nouvelle) {
        liste.clear();
        if (nouvelle != null) liste.addAll(nouvelle);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Vh onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Vh(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_ticket_admin, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Vh h, int position) {
        Modeles.Ticket t = liste.get(position);
        h.numero.setText(t.numero);
        h.patient.setText(t.patient);
        h.medecin.setText(T.t("Dr") + " " + t.medecin);
        h.quand.setText(Format.heure(t.heureDebut) + " · " + (t.personnesDevant <= 0
                ? T.t("Position") + " " + t.position
                : T.f("%d personnes devant", t.personnesDevant)));
        h.statut.setText(Format.statut(t.statut));
        int fond, texte;
        if ("EN_COURS".equals(t.statut)) {
            fond = R.drawable.fond_badge_vert;
            texte = R.color.vert;
        } else if ("EN_ATTENTE".equals(t.statut)) {
            fond = R.drawable.fond_badge;
            texte = R.color.bleu;
        } else {
            fond = R.drawable.fond_badge_gris;
            texte = R.color.gris;
        }
        h.statut.setBackgroundResource(fond);
        h.statut.setTextColor(ContextCompat.getColor(h.itemView.getContext(), texte));
    }

    @Override
    public int getItemCount() {
        return liste.size();
    }

    static class Vh extends RecyclerView.ViewHolder {
        final TextView numero, patient, medecin, quand, statut;

        Vh(View v) {
            super(v);
            numero = v.findViewById(R.id.numero);
            patient = v.findViewById(R.id.patient);
            medecin = v.findViewById(R.id.medecin);
            quand = v.findViewById(R.id.quand);
            statut = v.findViewById(R.id.statut);
        }
    }
}
