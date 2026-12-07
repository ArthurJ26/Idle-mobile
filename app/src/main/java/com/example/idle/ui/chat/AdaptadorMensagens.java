package com.example.idle.ui.chat;

import android.view.*;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.idle.R;
import com.example.idle.dados.modelo.mensagem;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class AdaptadorMensagens extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    private List<mensagem> lista;
    private String usuarioAtualId;
    private boolean isGrupo;

    // Cache de nomes: uid → nome, evita buscar no Firestore toda vez
    private final Map<String, String> cacheNomes = new HashMap<>();

    private static final int ENVIADA = 1;
    private static final int RECEBIDA = 2;

    public AdaptadorMensagens(List<mensagem> lista, String usuarioAtualId) {
        this(lista, usuarioAtualId, false);
    }

    public AdaptadorMensagens(List<mensagem> lista, String usuarioAtualId, boolean isGrupo) {
        this.lista = lista;
        this.usuarioAtualId = usuarioAtualId;
        this.isGrupo = isGrupo;
    }

    public void setIsGrupo(boolean isGrupo) {
        this.isGrupo = isGrupo;
        notifyDataSetChanged();
    }

    @Override
    public int getItemViewType(int position) {
        mensagem m = lista.get(position);
        if (m.remetenteId == null) return RECEBIDA;
        return m.remetenteId.equals(usuarioAtualId) ? ENVIADA : RECEBIDA;
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {

        if (viewType == ENVIADA) {
            View view = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_mensagem_enviada, parent, false);
            return new ViewHolderEnviada(view);
        } else {
            View view = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_mensagem_recebida, parent, false);
            return new ViewHolderRecebida(view);
        }
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {

        mensagem msg = lista.get(position);

        if (holder instanceof ViewHolderEnviada) {
            ((ViewHolderEnviada) holder).texto.setText(msg.texto);

        } else {
            ViewHolderRecebida h = (ViewHolderRecebida) holder;
            h.texto.setText(msg.texto);

            if (isGrupo && msg.remetenteId != null) {

                // Verifica se a mensagem anterior é do mesmo remetente
                boolean mesmoRemetenteAnterior = position > 0
                        && msg.remetenteId.equals(lista.get(position - 1).remetenteId);

                if (mesmoRemetenteAnterior) {
                    // Não repete o nome em mensagens consecutivas do mesmo usuário
                    h.textNomeRemetente.setVisibility(View.GONE);
                } else {
                    h.textNomeRemetente.setVisibility(View.VISIBLE);

                    // Busca nome no cache ou no Firestore
                    String nomeCached = cacheNomes.get(msg.remetenteId);

                    if (nomeCached != null) {
                        h.textNomeRemetente.setText(nomeCached);
                    } else {
                        h.textNomeRemetente.setText("...");
                        buscarNome(msg.remetenteId, h.textNomeRemetente);
                    }
                }

            } else {
                h.textNomeRemetente.setVisibility(View.GONE);
            }
        }
    }

    private void buscarNome(String uid, TextView destino) {

        FirebaseFirestore.getInstance()
                .collection("usuarios")
                .document(uid)
                .get()
                .addOnSuccessListener(doc -> {

                    String nome = doc.getString("nome");
                    if (nome == null) nome = "Usuário";

                    cacheNomes.put(uid, nome);
                    destino.setText(nome);
                });
    }

    @Override
    public int getItemCount() {
        return lista.size();
    }

    public void atualizarLista(List<mensagem> novaLista) {
        lista = novaLista;
        notifyDataSetChanged();
    }

    static class ViewHolderEnviada extends RecyclerView.ViewHolder {
        TextView texto;

        ViewHolderEnviada(View itemView) {
            super(itemView);
            texto = itemView.findViewById(R.id.textMensagem);
        }
    }

    static class ViewHolderRecebida extends RecyclerView.ViewHolder {
        TextView texto;
        TextView textNomeRemetente;

        ViewHolderRecebida(View itemView) {
            super(itemView);
            texto = itemView.findViewById(R.id.textMensagem);
            textNomeRemetente = itemView.findViewById(R.id.textNomeRemetente);
        }
    }
}
