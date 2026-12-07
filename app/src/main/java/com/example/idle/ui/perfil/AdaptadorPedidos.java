package com.example.idle.ui.perfil;

import android.view.*;
import android.widget.*;
import androidx.recyclerview.widget.RecyclerView;
import com.example.idle.R;
import com.example.idle.dados.modelo.Amigo;
import java.util.List;

public class AdaptadorPedidos extends RecyclerView.Adapter<AdaptadorPedidos.ViewHolder> {

    public interface Listener {
        void onAceitar(Amigo amigo);
        void onIgnorar(Amigo amigo);
    }

    private List<Amigo> lista;
    private Listener listener;

    public AdaptadorPedidos(List<Amigo> lista, Listener listener) {
        this.lista = lista;
        this.listener = listener;
    }

    @Override
    public ViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_pedido, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(ViewHolder holder, int position) {

        Amigo amigo = lista.get(position);

        holder.nome.setText(amigo.nome);

        holder.btnAceitar.setOnClickListener(v -> listener.onAceitar(amigo));
        holder.btnIgnorar.setOnClickListener(v -> listener.onIgnorar(amigo));
    }

    @Override
    public int getItemCount() {
        return lista.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {

        TextView nome;
        Button btnAceitar, btnIgnorar;

        ViewHolder(View v) {
            super(v);
            nome = v.findViewById(R.id.textNome);
            btnAceitar = v.findViewById(R.id.btnAceitar);
            btnIgnorar = v.findViewById(R.id.btnIgnorar);
        }
    }
}