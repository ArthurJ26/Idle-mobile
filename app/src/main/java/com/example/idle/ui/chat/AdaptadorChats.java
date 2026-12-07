package com.example.idle.ui.chat;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.util.Base64;
import android.view.*;
import android.widget.*;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.idle.R;
import com.example.idle.dados.modelo.conversa;
import com.example.idle.utils.StatusUsuario;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.List;

public class AdaptadorChats extends RecyclerView.Adapter<AdaptadorChats.ViewHolder> {

    private List<conversa> lista;
    private OnChatClick listener;

    public interface OnChatClick {
        void onClick(conversa c);
    }

    public AdaptadorChats(List<conversa> lista, OnChatClick listener) {
        this.lista = lista;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_chat, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {

        conversa c = lista.get(position);

        // Para o observador de status anterior antes de rebindar (RecyclerView recicla views)
        if (holder.statusObservador != null) {
            holder.statusObservador.parar();
            holder.statusObservador = null;
        }

        holder.textUltima.setText(c.ultimaMensagem != null ? c.ultimaMensagem : "");
        holder.imagePerfil.setImageResource(android.R.drawable.sym_def_app_icon);
        holder.badgeStatus.setVisibility(View.GONE);

        String nomeGrupo = c.nomeGrupo;
        boolean isGrupo = nomeGrupo != null && !nomeGrupo.isEmpty() && !nomeGrupo.equals("Chat");

        if (isGrupo) {
            // Chat de grupo/time — sem badge de status individual
            holder.textNome.setText(nomeGrupo);
            holder.imagePerfil.setImageResource(android.R.drawable.ic_menu_myplaces);

        } else {
            // Chat individual — busca dados e status (online/offline/não perturbe) do outro usuário
            String meuId = FirebaseAuth.getInstance().getUid();
            String outroId = null;

            if (c.participantes != null) {
                for (String id : c.participantes) {
                    if (!id.equals(meuId)) {
                        outroId = id;
                        break;
                    }
                }
            }

            if (outroId == null) {
                holder.textNome.setText("Usuário");
                holder.itemView.setOnClickListener(v -> listener.onClick(c));
                return;
            }

            final String outroIdFinal = outroId;

            FirebaseFirestore.getInstance()
                    .collection("usuarios")
                    .document(outroIdFinal)
                    .get()
                    .addOnSuccessListener(doc -> {

                        if (!doc.exists()) return;

                        String nome = doc.getString("nome");
                        String foto = doc.getString("foto");

                        holder.textNome.setText(nome != null ? nome : "Usuário");

                        if (foto != null && !foto.isEmpty()) {
                            Bitmap bitmap = base64ToBitmap(foto);
                            if (bitmap != null) holder.imagePerfil.setImageBitmap(bitmap);
                        }
                    });

            // Badge de status ao vivo (online/offline automático + não perturbe manual)
            holder.statusObservador = StatusUsuario.observar(outroIdFinal, holder.badgeStatus, null);
        }

        holder.itemView.setOnClickListener(v -> listener.onClick(c));
    }

    @Override
    public void onViewRecycled(@NonNull ViewHolder holder) {
        super.onViewRecycled(holder);
        if (holder.statusObservador != null) {
            holder.statusObservador.parar();
            holder.statusObservador = null;
        }
    }

    @Override
    public int getItemCount() {
        return lista.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {

        ImageView imagePerfil, badgeStatus;
        TextView textNome, textUltima;
        StatusUsuario.Observador statusObservador;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            imagePerfil  = itemView.findViewById(R.id.imagePerfil);
            badgeStatus  = itemView.findViewById(R.id.badgeStatus);
            textNome     = itemView.findViewById(R.id.textNome);
            textUltima   = itemView.findViewById(R.id.textUltima);
        }
    }

    private Bitmap base64ToBitmap(String base64) {
        try {
            byte[] bytes = Base64.decode(base64, Base64.DEFAULT);
            return BitmapFactory.decodeByteArray(bytes, 0, bytes.length);
        } catch (Exception e) {
            return null;
        }
    }
}
