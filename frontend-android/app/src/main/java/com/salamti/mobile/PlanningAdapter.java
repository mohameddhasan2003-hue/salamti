package com.salamti.mobile;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.salamti.mobile.api.Modeles;
import com.salamti.mobile.util.Format;
import com.salamti.mobile.util.T;

import java.util.ArrayList;
import java.util.List;

/** Liste du planning du médecin : un rendez-vous par carte, avec Démarrer / Terminer. */
public class PlanningAdapter extends RecyclerView.Adapter<PlanningAdapter.Vh> {

    public interface Ecouteur {
        void surDemarrer(Modeles.RendezVous r);
        void surTerminer(Modeles.RendezVous r);
        void surOuvrir(Modeles.RendezVous r);
    }

    private final List<Modeles.RendezVous> liste = new ArrayList<>();
    private final Ecouteur ecouteur;
    private boolean aujourdhui = true;

    public PlanningAdapter(Ecouteur ecouteur) {
        this.ecouteur = ecouteur;
    }

    public void remplacer(List<Modeles.RendezVous> nouvelle, boolean aujourdhui) {
        this.aujourdhui = aujourdhui;
        liste.clear();
        if (nouvelle != null) liste.addAll(nouvelle);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Vh onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Vh(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_planning, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Vh h, int position) {
        Modeles.RendezVous r = liste.get(position);
        h.heureDebut.setText(Format.heure(r.heureDebut));
        h.heureFin.setText(Format.heure(r.heureFin));
        h.patient.setText(r.patient);

        boolean aTicket = r.ticketNumero != null && !r.ticketNumero.isEmpty();
        h.ticket.setVisibility(aTicket ? View.VISIBLE : View.GONE);
        if (aTicket) h.ticket.setText(T.t("Ticket : ") + r.ticketNumero);

        boolean aMotif = r.motif != null && !r.motif.trim().isEmpty();
        h.motif.setVisibility(aMotif ? View.VISIBLE : View.GONE);
        if (aMotif) h.motif.setText(T.t("Motif : ") + r.motif);

        // La pastille suit l'état du ticket quand il existe, sinon l'état du rendez-vous.
        String etat = r.ticketStatut != null ? r.ticketStatut : r.statut;
        h.statut.setText(Format.statut(etat));
        int fond, texte;
        if ("EN_COURS".equals(etat)) {
            fond = R.drawable.fond_badge_vert;
            texte = R.color.vert;
        } else if ("ANNULE".equals(etat)) {
            fond = R.drawable.fond_badge_rouge;
            texte = R.color.rouge;
        } else if ("TERMINE".equals(etat)) {
            fond = R.drawable.fond_badge_gris;
            texte = R.color.gris;
        } else {
            fond = R.drawable.fond_badge;
            texte = R.color.bleu;
        }
        h.statut.setBackgroundResource(fond);
        h.statut.setTextColor(ContextCompat.getColor(h.itemView.getContext(), texte));

        // Bouton d'action : Terminer si en consultation, Démarrer si en attente (aujourd'hui seulement).
        boolean enCours = "EN_COURS".equals(r.ticketStatut);
        boolean peutDemarrer = aujourdhui && "CONFIRME".equals(r.statut) && "EN_ATTENTE".equals(r.ticketStatut);
        if (enCours) {
            h.btnAction.setVisibility(View.VISIBLE);
            h.btnAction.setText(T.t("Terminer la consultation"));
            h.btnAction.setBackgroundTintList(ContextCompat.getColorStateList(h.itemView.getContext(), R.color.vert));
            h.btnAction.setOnClickListener(v -> ecouteur.surTerminer(r));
        } else if (peutDemarrer) {
            h.btnAction.setVisibility(View.VISIBLE);
            h.btnAction.setText(T.t("Démarrer la consultation"));
            h.btnAction.setBackgroundTintList(ContextCompat.getColorStateList(h.itemView.getContext(), R.color.bleu));
            h.btnAction.setOnClickListener(v -> ecouteur.surDemarrer(r));
        } else {
            h.btnAction.setVisibility(View.GONE);
        }

        // Dossier du patient et consultation : tant que le rendez-vous n'est pas annulé.
        boolean annule = "ANNULE".equals(r.statut);
        h.btnConsultation.setVisibility(annule ? View.GONE : View.VISIBLE);
        boolean saisie = enCours || "TERMINE".equals(r.statut);
        h.btnConsultation.setText(T.t(saisie ? "Consultation et prescription" : "Dossier du patient"));
        h.btnConsultation.setOnClickListener(v -> ecouteur.surOuvrir(r));
    }

    @Override
    public int getItemCount() {
        return liste.size();
    }

    static class Vh extends RecyclerView.ViewHolder {
        final TextView heureDebut, heureFin, patient, ticket, motif, statut;
        final MaterialButton btnAction, btnConsultation;

        Vh(View v) {
            super(v);
            heureDebut = v.findViewById(R.id.heureDebut);
            heureFin = v.findViewById(R.id.heureFin);
            patient = v.findViewById(R.id.patient);
            ticket = v.findViewById(R.id.ticket);
            motif = v.findViewById(R.id.motif);
            statut = v.findViewById(R.id.statut);
            btnAction = v.findViewById(R.id.btnAction);
            btnConsultation = v.findViewById(R.id.btnConsultation);
        }
    }
}
