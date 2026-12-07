package com.example.idle.ui.chat;

import android.view.*;
import android.widget.*;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.idle.R;
import com.example.idle.dados.modelo.Amigo;

import java.util.List;

public class AdaptadorSelecaoAmigos extends RecyclerView.Adapter<AdaptadorSelecaoAmigos.ViewHolder> {

    public interface OnSelectionChanged {
        void onChange();
    }

    private List<Amigo> lista;
    private List<Amigo> selecionados;
    private OnSelectionChanged callback;

    public AdaptadorSelecaoAmigos(List<Amigo> lista, List<Amigo> selecionados, OnSelectionChanged callback) {
        this.lista = lista;
        this.selecionados = selecionados;
        this.callback = callback;
    }

    // Construtor de compatibilidade (sem callback)
    public AdaptadorSelecaoAmigos(List<Amigo> lista, List<Amigo> selecionados) {
        this(lista, selecionados, null);
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_amigo_selecao, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {

        Amigo amigo = lista.get(position);
        holder.nome.setText(amigo.nome);

        boolean selecionado = selecionados.contains(amigo);
        holder.checkbox.setChecked(selecionado);

        holder.itemView.setOnClickListener(v -> {
            if (selecionados.contains(amigo)) {
                selecionados.remove(amigo);
                holder.checkbox.setChecked(false);
            } else {
                selecionados.add(amigo);
                holder.checkbox.setChecked(true);
            }
            if (callback != null) callback.onChange();
        });
    }

    @Override
    public int getItemCount() {
        return lista.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView nome;
        CheckBox checkbox;

        ViewHolder(View v) {
            super(v);
            nome = v.findViewById(R.id.textNome);
            checkbox = v.findViewById(R.id.checkbox);
        }
    }
}
