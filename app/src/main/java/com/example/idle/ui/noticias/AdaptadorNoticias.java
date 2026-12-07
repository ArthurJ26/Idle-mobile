package com.example.idle.ui.noticias;

import android.content.Intent;
import android.net.Uri;
import android.view.*;
import android.widget.*;

import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.idle.R;
import com.example.idle.dados.modelo.Noticia;

import java.util.List;

public class AdaptadorNoticias extends RecyclerView.Adapter<AdaptadorNoticias.ViewHolder> {

    private List<Noticia> lista;

    public AdaptadorNoticias(List<Noticia> lista) {
        this.lista = lista;
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView titulo, descricao;
        ImageView imagem;

        public ViewHolder(View itemView) {
            super(itemView);
            titulo = itemView.findViewById(R.id.textTitulo);
            descricao = itemView.findViewById(R.id.textDescricao);
            imagem = itemView.findViewById(R.id.imageNoticia);
        }
    }

    @Override
    public ViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_noticia, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(ViewHolder holder, int position) {

        Noticia n = lista.get(position);

        holder.titulo.setText(n.title);
        holder.descricao.setText(n.description);

        Glide.with(holder.itemView.getContext())
                .load(n.urlToImage)
                .into(holder.imagem);

        // 🔥 CLIQUE NA NOTÍCIA
        holder.itemView.setOnClickListener(v -> {

            if (n.url != null && !n.url.isEmpty()) {

                Intent intent = new Intent(Intent.ACTION_VIEW);
                intent.setData(Uri.parse(n.url));

                v.getContext().startActivity(intent);
            } else {
                Toast.makeText(v.getContext(), "Link indisponível", Toast.LENGTH_SHORT).show();
            }
        });
    }

    @Override
    public int getItemCount() {
        return lista.size();
    }
}