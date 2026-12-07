package com.example.idle.ui.matchmaking;

import android.view.*;
import android.widget.*;

import androidx.recyclerview.widget.RecyclerView;

import com.example.idle.R;
import com.example.idle.dados.modelo.usuario;

import java.util.List;

public class AdaptadorJogadores extends RecyclerView.Adapter<AdaptadorJogadores.ViewHolder> {

    public interface OnConvidarClick { void onClick(usuario jogador); }

    private List<usuario>  lista;
    private OnConvidarClick listener;

    public AdaptadorJogadores(List<usuario> lista, OnConvidarClick listener) {
        this.lista    = lista;
        this.listener = listener;
    }

    @Override
    public ViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_jogador, parent, false);
        return new ViewHolder(v);
    }

    @Override
    public void onBindViewHolder(ViewHolder h, int position) {
        usuario u = lista.get(position);
        h.nome.setText(u.nome != null ? u.nome : "Jogador");

        if (u.jogoQueEstouBuscando != null && !u.jogoQueEstouBuscando.isEmpty()) {
            String modo = (u.modoProcurando != null && !u.modoProcurando.isEmpty())
                    ? u.modoProcurando : "";
            h.bio.setText(u.jogoQueEstouBuscando + (modo.isEmpty() ? "" : "  —  " + modo));
        } else {
            h.bio.setText(u.bio != null ? u.bio : "");
        }

        h.btnConvidar.setOnClickListener(v -> { if (listener != null) listener.onClick(u); });
    }

    @Override public int getItemCount() { return lista.size(); }

    public void atualizarLista(List<usuario> nova) { lista = nova; notifyDataSetChanged(); }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView nome, bio;
        Button   btnConvidar;
        ViewHolder(View v) {
            super(v);
            nome        = v.findViewById(R.id.textNome);
            bio         = v.findViewById(R.id.textBio);
            btnConvidar = v.findViewById(R.id.btnConvidar);
        }
    }
}
