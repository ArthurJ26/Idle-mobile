package com.example.idle.ui.promocoes;

import android.content.Intent;
import android.net.Uri;
import android.view.*;
import android.widget.*;

import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.idle.R;
import com.example.idle.dados.modelo.Promocao;
import com.example.idle.utils.ConversorMoeda;

import java.util.List;

public class AdaptadorPromocoes extends RecyclerView.Adapter<AdaptadorPromocoes.ViewHolder> {

    private List<Promocao> lista;
    private boolean mostrarBotao;

    public AdaptadorPromocoes(List<Promocao> lista) {
        this.lista = lista;
        this.mostrarBotao = true;
    }

    public AdaptadorPromocoes(List<Promocao> lista, boolean mostrarBotao) {
        this.lista = lista;
        this.mostrarBotao = mostrarBotao;
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {

        TextView titulo, preco, precoAntigo, desconto, loja;
        ImageView imagem;
        Button btnOutrasOfertas;

        public ViewHolder(View itemView) {
            super(itemView);

            titulo = itemView.findViewById(R.id.textTitulo);
            preco = itemView.findViewById(R.id.textPreco);
            precoAntigo = itemView.findViewById(R.id.textPrecoAntigo);
            desconto = itemView.findViewById(R.id.textDesconto);
            loja = itemView.findViewById(R.id.textLoja);
            imagem = itemView.findViewById(R.id.imageJogo);
            btnOutrasOfertas = itemView.findViewById(R.id.btnOutrasOfertas);
        }
    }

    @Override
    public ViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_promocao, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(ViewHolder holder, int position) {

        Promocao p = lista.get(position);

        holder.titulo.setText(p.title);

        // 🔥 CONVERSÃO PARA REAL
        holder.preco.setText(ConversorMoeda.paraReal(p.salePrice));
        holder.precoAntigo.setText(ConversorMoeda.paraReal(p.normalPrice));

        holder.precoAntigo.setPaintFlags(
                holder.precoAntigo.getPaintFlags() | android.graphics.Paint.STRIKE_THRU_TEXT_FLAG
        );

        double desconto = 100 - ((Double.parseDouble(p.salePrice) / Double.parseDouble(p.normalPrice)) * 100);
        holder.desconto.setText("-" + (int) desconto + "%");

        // 🔥 NOME DA LOJA
        holder.loja.setText(p.getNomeLoja());

        Glide.with(holder.itemView.getContext())
                .load(p.thumb)
                .into(holder.imagem);

        // 🔥 abre página da oferta
        holder.itemView.setOnClickListener(v -> {
            String url = "https://www.cheapshark.com/redirect?dealID=" + p.dealID;
            v.getContext().startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
        });

        // 🔥 botão outras ofertas
        if (mostrarBotao) {
            holder.btnOutrasOfertas.setVisibility(View.VISIBLE);

            holder.btnOutrasOfertas.setOnClickListener(v -> {
                Intent intent = new Intent(v.getContext(), ListaOfertasActivity.class);
                intent.putExtra("titulo", p.title);
                v.getContext().startActivity(intent);
            });

        } else {
            holder.btnOutrasOfertas.setVisibility(View.GONE);
        }
    }

    @Override
    public int getItemCount() {
        return lista.size();
    }
}