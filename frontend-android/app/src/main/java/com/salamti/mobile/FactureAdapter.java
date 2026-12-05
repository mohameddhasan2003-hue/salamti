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

/** Liste de factures : vue patient (lecture) ou administrateur (avec le bouton de paiement). */
public class FactureAdapter extends RecyclerView.Adapter<FactureAdapter.Vh> {

    public interface Ecouteur {
        void surPayer(Modeles.Facture f);
    }

    private final List<Modeles.Facture> liste = new ArrayList<>();
    private final boolean admin;
    private final Ecouteur ecouteur;

    public FactureAdapter(boolean admin, Ecouteur ecouteur) {
        this.admin = admin;
        this.ecouteur = ecouteur;
    }

    public void remplacer(List<Modeles.Facture> nouvelle) {
        liste.clear();
        if (nouvelle != null) liste.addAll(nouvelle);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Vh onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Vh(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_facture, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Vh h, int position) {
        Modeles.Facture f = liste.get(position);
        boolean payee = "PAYEE".equals(f.statut);
        h.numero.setText(f.numero);
        h.quand.setText(Format.dateHeure(f.dateEmission));
        if (admin) {
            h.detail.setText(f.patient + " · " + T.t("Dr") + " " + f.medecin);
        } else {
            h.detail.setText(T.t("Dr") + " " + f.medecin + " · " + f.specialite);
        }
        StringBuilder sb = new StringBuilder();
        if (f.lignes != null) {
            for (Modeles.LigneFacture l : f.lignes) {
                if (sb.length() > 0) sb.append("\n");
                sb.append(l.libelle).append(" : ").append(Format.montant(l.montant));
            }
        }
        h.lignes.setText(sb.toString());
        h.total.setText(Format.montant(f.total));

        h.statut.setText(T.t(payee ? "Payée" : "Non payée"));
        h.statut.setBackgroundResource(payee ? R.drawable.fond_badge_vert : R.drawable.fond_badge_rouge);
        h.statut.setTextColor(ContextCompat.getColor(h.itemView.getContext(), payee ? R.color.vert : R.color.rouge));

        if (payee) {
            String txt = T.t("Payée le ") + Format.dateHeure(f.datePaiement);
            if (admin && f.paiementPar != null) txt += " · " + f.paiementPar;
            h.paiement.setText(txt);
            h.paiement.setVisibility(View.VISIBLE);
        } else {
            h.paiement.setVisibility(View.GONE);
        }

        boolean payable = admin && !payee;
        h.btnPayer.setVisibility(payable ? View.VISIBLE : View.GONE);
        h.btnPayer.setText(T.t("Enregistrer le paiement"));
        h.btnPayer.setOnClickListener(v -> {
            if (ecouteur != null) ecouteur.surPayer(f);
        });
    }

    @Override
    public int getItemCount() {
        return liste.size();
    }

    static class Vh extends RecyclerView.ViewHolder {
        final TextView numero, statut, quand, detail, lignes, total, paiement;
        final MaterialButton btnPayer;

        Vh(View v) {
            super(v);
            numero = v.findViewById(R.id.numero);
            statut = v.findViewById(R.id.statut);
            quand = v.findViewById(R.id.quand);
            detail = v.findViewById(R.id.detail);
            lignes = v.findViewById(R.id.lignes);
            total = v.findViewById(R.id.total);
            paiement = v.findViewById(R.id.paiement);
            btnPayer = v.findViewById(R.id.btnPayer);
        }
    }
}
