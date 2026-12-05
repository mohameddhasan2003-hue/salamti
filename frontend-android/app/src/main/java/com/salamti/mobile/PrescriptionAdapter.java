package com.salamti.mobile;

import android.content.Intent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.google.gson.Gson;
import com.salamti.mobile.api.Modeles;
import com.salamti.mobile.util.Format;
import com.salamti.mobile.util.T;

import java.util.ArrayList;
import java.util.List;

/** Liste des prescriptions du patient : date, médecin, diagnostic et médicaments. */
public class PrescriptionAdapter extends RecyclerView.Adapter<PrescriptionAdapter.Vh> {

    private final List<Modeles.PrescriptionResponse> liste = new ArrayList<>();

    public void remplacer(List<Modeles.PrescriptionResponse> nouvelle) {
        liste.clear();
        if (nouvelle != null) liste.addAll(nouvelle);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Vh onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Vh(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_prescription, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Vh h, int position) {
        Modeles.PrescriptionResponse p = liste.get(position);
        String jour = p.date != null && p.date.length() >= 10 ? Format.dateLongue(p.date.substring(0, 10)) : "";
        h.quand.setText(jour);
        h.medecin.setText(T.t("Dr") + " " + p.medecin + " · " + p.specialite);
        h.diagnostic.setText(T.t("Diagnostic : ") + p.diagnostic);
        h.voir.setText(T.t("Voir le détail ›"));
        h.itemView.setOnClickListener(v -> {
            Intent i = new Intent(v.getContext(), PrescriptionDetailActivity.class);
            i.putExtra(PrescriptionDetailActivity.EXTRA_JSON, new Gson().toJson(p));
            v.getContext().startActivity(i);
        });
        h.lignes.removeAllViews();
        if (p.lignes == null) return;
        for (Modeles.LignePrescription l : p.lignes) {
            TextView t = new TextView(h.itemView.getContext());
            t.setText("• " + l.medicament + "\n   " + T.t("Posologie : ") + l.posologie + "\n   " + T.t("Durée : ") + l.duree);
            t.setTextColor(ContextCompat.getColor(h.itemView.getContext(), R.color.bleu_fonce));
            t.setTextSize(14);
            t.setPadding(0, 0, 0, Math.round(8 * h.itemView.getResources().getDisplayMetrics().density));
            h.lignes.addView(t);
        }
    }

    @Override
    public int getItemCount() {
        return liste.size();
    }

    static class Vh extends RecyclerView.ViewHolder {
        final TextView quand, medecin, diagnostic, voir;
        final LinearLayout lignes;

        Vh(View v) {
            super(v);
            quand = v.findViewById(R.id.quand);
            medecin = v.findViewById(R.id.medecin);
            diagnostic = v.findViewById(R.id.diagnostic);
            lignes = v.findViewById(R.id.lignes);
            voir = v.findViewById(R.id.voir);
        }
    }
}
