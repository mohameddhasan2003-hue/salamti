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

/** Liste des rendez-vous du patient (à venir ou passés). */
public class RendezVousAdapter extends RecyclerView.Adapter<RendezVousAdapter.Vh> {

    public interface Ecouteur {
        void surAnnuler(Modeles.RendezVous rendezVous);
    }

    private final List<Modeles.RendezVous> liste = new ArrayList<>();
    private final Ecouteur ecouteur;
    /** Le bouton « Annuler » n'existe que pour les rendez-vous à venir. */
    private boolean annulationPossible = true;

    public RendezVousAdapter(Ecouteur ecouteur) {
        this.ecouteur = ecouteur;
    }

    public void remplacer(List<Modeles.RendezVous> nouvelle, boolean annulationPossible) {
        this.annulationPossible = annulationPossible;
        liste.clear();
        if (nouvelle != null) liste.addAll(nouvelle);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Vh onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Vh(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_rendez_vous, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Vh h, int position) {
        Modeles.RendezVous r = liste.get(position);
        h.jourSemaine.setText(Format.jourSemaine(r.date));
        h.jourNum.setText(Format.jourNum(r.date));
        h.mois.setText(Format.moisCourt(r.date));

        h.nom.setText(T.t("Dr") + " " + r.medecin);
        h.specialite.setText(r.specialite);
        h.quand.setText(Format.heure(r.heureDebut));

        // Pastille de statut : vert (confirmé), rouge (annulé), gris (terminé ou autre)
        h.statut.setText(Format.statut(r.statut));
        int fond, texte;
        if ("CONFIRME".equals(r.statut)) {
            fond = R.drawable.fond_badge_vert;
            texte = R.color.vert;
        } else if ("ANNULE".equals(r.statut)) {
            fond = R.drawable.fond_badge_rouge;
            texte = R.color.rouge;
        } else {
            fond = R.drawable.fond_badge_gris;
            texte = R.color.gris;
        }
        h.statut.setBackgroundResource(fond);
        h.statut.setTextColor(ContextCompat.getColor(h.itemView.getContext(), texte));

        boolean aMotif = r.motif != null && !r.motif.trim().isEmpty();
        h.motif.setVisibility(aMotif ? View.VISIBLE : View.GONE);
        if (aMotif) h.motif.setText(T.t("Motif : ") + r.motif);

        boolean aTicket = r.ticketNumero != null && !r.ticketNumero.isEmpty();
        h.ticket.setVisibility(aTicket ? View.VISIBLE : View.GONE);
        if (aTicket) h.ticket.setText(T.t("Ticket : ") + r.ticketNumero);

        boolean peutAnnuler = annulationPossible && "CONFIRME".equals(r.statut);
        h.btnAnnuler.setVisibility(peutAnnuler ? View.VISIBLE : View.GONE);
        h.btnAnnuler.setText(T.t("Annuler le rendez-vous"));
        h.btnAnnuler.setOnClickListener(v -> ecouteur.surAnnuler(r));
    }

    @Override
    public int getItemCount() {
        return liste.size();
    }

    static class Vh extends RecyclerView.ViewHolder {
        final TextView jourSemaine, jourNum, mois, nom, specialite, statut, quand, motif, ticket, btnAnnuler;

        Vh(@NonNull View v) {
            super(v);
            jourSemaine = v.findViewById(R.id.jourSemaine);
            jourNum = v.findViewById(R.id.jourNum);
            mois = v.findViewById(R.id.mois);
            nom = v.findViewById(R.id.nom);
            specialite = v.findViewById(R.id.specialite);
            statut = v.findViewById(R.id.statut);
            quand = v.findViewById(R.id.quand);
            motif = v.findViewById(R.id.motif);
            ticket = v.findViewById(R.id.ticket);
            btnAnnuler = v.findViewById(R.id.btnAnnuler);
        }
    }
}
