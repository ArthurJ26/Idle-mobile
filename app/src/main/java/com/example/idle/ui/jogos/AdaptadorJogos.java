package com.example.idle.ui.jogos;

import android.os.Bundle;
import android.view.*;
import android.widget.*;

import androidx.fragment.app.FragmentActivity;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.idle.R;
import com.example.idle.dados.modelo.JogoIGDB;
import com.example.idle.ui.avaliacoes.AvaliarJogoFragment;

import java.util.List;

public class AdaptadorJogos extends RecyclerView.Adapter<AdaptadorJogos.ViewHolder> {

    private List<JogoIGDB> lista;

    public AdaptadorJogos(List<JogoIGDB> lista) {
        this.lista = lista;
    }

    @Override
    public ViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {

        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_jogo, parent, false);

        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(ViewHolder holder, int position) {

        JogoIGDB jogo = lista.get(position);

        holder.nome.setText(jogo.name);

        if (jogo.cover != null) {

            Glide.with(holder.itemView.getContext())
                    .load(jogo.getCapaUrl())
                    .into(holder.imagem);
        }

        // 🔥 ABRIR TELA DE AVALIAÇÃO
        holder.itemView.setOnClickListener(v -> {

            Bundle bundle = new Bundle();

            bundle.putString("jogoNome", jogo.name);

            String capaUrl = jogo.getCapaUrl();
            if (capaUrl != null) bundle.putString("jogoCapa", capaUrl);

            bundle.putInt("jogoId", jogo.id);

            AvaliarJogoFragment fragment =
                    new AvaliarJogoFragment();

            fragment.setArguments(bundle);

            FragmentActivity activity =
                    (FragmentActivity) holder.itemView.getContext();

            activity.getSupportFragmentManager()
                    .beginTransaction()
                    .replace(R.id.nav_host, fragment)
                    .addToBackStack(null)
                    .commit();
        });
    }

    @Override
    public int getItemCount() {
        return lista.size();
    }

    public void atualizarLista(List<JogoIGDB> novaLista) {
        lista = novaLista;
        notifyDataSetChanged();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {

        TextView nome, avaliacao;
        ImageView imagem;

        ViewHolder(View itemView) {
            super(itemView);

            nome = itemView.findViewById(R.id.textNomeJogo);
            avaliacao = itemView.findViewById(R.id.textAvaliacao);
            imagem = itemView.findViewById(R.id.imageJogo);
        }
    }
}