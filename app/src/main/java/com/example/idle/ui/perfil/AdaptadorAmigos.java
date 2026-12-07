package com.example.idle.ui.perfil;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.recyclerview.widget.RecyclerView;

import com.example.idle.R;
import com.example.idle.dados.modelo.Amigo;

import java.util.List;

public class AdaptadorAmigos extends RecyclerView.Adapter<AdaptadorAmigos.ViewHolder> {

    private List<Amigo> lista;
    private OnClick listener;

    // 🔥 Interface de clique
    public interface OnClick {
        void onClick(Amigo amigo);
    }

    public AdaptadorAmigos(List<Amigo> lista, OnClick listener) {
        this.lista = lista;
        this.listener = listener;
    }

    @Override
    public ViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {

        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_amigo, parent, false);

        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(ViewHolder holder, int position) {

        Amigo amigo = lista.get(position);

        holder.nome.setText(amigo.nome);

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onClick(amigo);
            }
        });
    }

    @Override
    public int getItemCount() {
        return lista.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {

        TextView nome;

        public ViewHolder(View itemView) {
            super(itemView);
            nome = itemView.findViewById(R.id.textNome);
        }
    }
}