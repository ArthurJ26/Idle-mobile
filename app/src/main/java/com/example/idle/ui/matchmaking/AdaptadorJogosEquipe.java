package com.example.idle.ui.matchmaking;

import android.view.*;
import android.widget.*;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.idle.R;
import com.example.idle.dados.modelo.JogoIGDB;

import java.util.List;

public class AdaptadorJogosEquipe extends RecyclerView.Adapter<AdaptadorJogosEquipe.ViewHolder> {

    public interface OnJogoClick {
        void onClick(JogoIGDB jogo);
    }

    private List<JogoIGDB> lista;
    private OnJogoClick listener;

    public AdaptadorJogosEquipe(List<JogoIGDB> lista,
                                OnJogoClick listener) {

        this.lista = lista;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent,
                                         int viewType) {

        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_jogo_equipe, parent, false);

        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder,
                                 int position) {

        JogoIGDB jogo = lista.get(position);

        holder.nome.setText(jogo.name);

        if (jogo.cover != null) {

            Glide.with(holder.itemView.getContext())
                    .load(jogo.getCapaUrl())
                    .into(holder.imagem);
        }

        holder.itemView.setOnClickListener(v ->
                listener.onClick(jogo)
        );
    }

    @Override
    public int getItemCount() {
        return lista.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {

        ImageView imagem;
        TextView nome;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);

            imagem = itemView.findViewById(R.id.imageJogo);
            nome = itemView.findViewById(R.id.textNomeJogo);
        }
    }
}