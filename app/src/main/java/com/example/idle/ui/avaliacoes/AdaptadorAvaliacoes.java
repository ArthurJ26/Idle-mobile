package com.example.idle.ui.avaliacoes;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.RatingBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.idle.R;
import com.example.idle.dados.modelo.Avaliacao;

import java.util.List;

public class AdaptadorAvaliacoes
        extends RecyclerView.Adapter<AdaptadorAvaliacoes.ViewHolder> {

    private List<Avaliacao> lista;

    public AdaptadorAvaliacoes(List<Avaliacao> lista) {
        this.lista = lista;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(
            @NonNull ViewGroup parent,
            int viewType
    ) {

        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_avaliacao,
                        parent,
                        false);

        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(
            @NonNull ViewHolder holder,
            int position
    ) {

        Avaliacao a = lista.get(position);

        holder.nomeJogo.setText(a.jogoNome);

        holder.texto.setText(a.texto);

        holder.ratingBar.setRating(a.nota);

        if (a.jogoCapa != null &&
                !a.jogoCapa.isEmpty()) {

            Glide.with(holder.itemView.getContext())
                    .load(normalizarCapa(a.jogoCapa))
                    .into(holder.imageJogo);
        }
    }

    @Override
    public int getItemCount() {
        return lista.size();
    }

    static class ViewHolder
            extends RecyclerView.ViewHolder {

        ImageView imageJogo;

        TextView nomeJogo;
        TextView texto;

        RatingBar ratingBar;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);

            imageJogo =
                    itemView.findViewById(R.id.imageJogo);

            nomeJogo =
                    itemView.findViewById(R.id.textNomeJogo);

            texto =
                    itemView.findViewById(R.id.textComentario);

            ratingBar =
                    itemView.findViewById(R.id.ratingBar);
        }
    }
    /**
     * Normaliza URLs de capa:
     * - URLs Steam: passam direto
     * - URLs IGDB antigas (//images.igdb): converte para t_cover_big_2x
     * - null/vazio: retorna null
     */
    private static String normalizarCapa(String url) {
        if (url == null || url.isEmpty()) return null;
        // URL Steam: já está no formato correto
        if (url.contains("steamstatic.com") || url.contains("akamai")) return url;
        // URL IGDB sem protocolo
        if (url.startsWith("//")) url = "https:" + url;
        // Melhora qualidade: substitui tamanhos menores pelo cover_big_2x
        url = url.replace("t_thumb", "t_cover_big_2x")
                 .replace("t_cover_small", "t_cover_big_2x")
                 .replace("/t_cover_big/", "/t_cover_big_2x/");
        return url;
    }

}