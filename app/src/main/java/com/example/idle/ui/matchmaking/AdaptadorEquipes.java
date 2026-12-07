package com.example.idle.ui.matchmaking;

import android.app.AlertDialog;
import android.content.Context;
import android.view.*;
import android.widget.*;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.idle.R;
import com.example.idle.dados.modelo.Equipe;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.*;

public class AdaptadorEquipes extends RecyclerView.Adapter<AdaptadorEquipes.ViewHolder> {

    private List<Equipe> lista;

    public AdaptadorEquipes(List<Equipe> lista) { this.lista = lista; }

    @NonNull @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_equipe, parent, false);
        return new ViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder h, int position) {
        Equipe equipe  = lista.get(position);
        String meuUid  = FirebaseAuth.getInstance().getUid();
        boolean estouNa = equipe.membros != null && equipe.membros.contains(meuUid);
        int atual = equipe.membros != null ? equipe.membros.size() : 0;
        boolean timeCheio = atual >= equipe.maxJogadores;

        h.nomeEquipe.setText(equipe.nomeEquipe);
        h.jogo.setText(equipe.jogoNome);
        h.modo.setText("Modo: " + equipe.modo);
        h.quantidade.setText(atual + "/" + equipe.maxJogadores + " jogadores");

        if (equipe.jogoCapa != null && !equipe.jogoCapa.isEmpty())
            Glide.with(h.itemView).load(normalizarCapa(equipe.jogoCapa)).into(h.imageJogo);

        if (estouNa) {
            h.btnEntrar.setVisibility(View.GONE);
            h.btnSair.setVisibility(View.VISIBLE);
            h.btnVerMembros.setVisibility(View.VISIBLE);
            h.btnCriarChat.setVisibility(View.GONE); // chat do time é criado automaticamente
        } else {
            h.btnEntrar.setVisibility(timeCheio ? View.GONE : View.VISIBLE);
            h.btnSair.setVisibility(View.GONE);
            h.btnVerMembros.setVisibility(View.GONE);
            h.btnCriarChat.setVisibility(View.GONE);
        }

        // ─── Entrar ───────────────────────────────────────────────────
        h.btnEntrar.setOnClickListener(v -> {
            if (equipe.membros != null && equipe.membros.size() >= equipe.maxJogadores) {
                Toast.makeText(h.itemView.getContext(), "Equipe cheia", Toast.LENGTH_SHORT).show();
                return;
            }
            if (equipe.membros == null) equipe.membros = new ArrayList<>();
            if (!equipe.membros.contains(meuUid)) equipe.membros.add(meuUid);
            com.example.idle.utils.EquipeHelper.entrar(equipe.id, meuUid,
                    () -> notifyDataSetChanged());
        });

        // ─── Sair ─────────────────────────────────────────────────────
        h.btnSair.setOnClickListener(v ->
            new AlertDialog.Builder(h.itemView.getContext())
                .setTitle("Sair da equipe")
                .setMessage("Tem certeza?")
                .setPositiveButton("Sair", (d, w) -> {
                    if (equipe.membros != null) equipe.membros.remove(meuUid);
                    FirebaseFirestore db = FirebaseFirestore.getInstance();
                    com.example.idle.utils.EquipeHelper.sair(equipe.id, meuUid);
                    if (equipe.membros == null || equipe.membros.isEmpty()) {
                        db.collection("equipes").document(equipe.id).delete();
                        lista.remove(position);
                        notifyItemRemoved(position);
                    } else {
                        db.collection("equipes").document(equipe.id)
                                .update("membros", equipe.membros);
                        notifyItemChanged(position);
                    }
                })
                .setNegativeButton("Cancelar", null).show()
        );

        // ─── Ver membros (com opção de remover) ──────────────────────
        h.btnVerMembros.setOnClickListener(v -> mostrarMembros(equipe, meuUid, h.itemView.getContext(), position));

        // ─── Criar chat do time ───────────────────────────────────────
        h.btnCriarChat.setOnClickListener(v ->
            criarChatSeNaoExiste(equipe, h.itemView.getContext())
        );
    }

    /** Mostra membros com opção de remover (somente líder pode remover) */
    private void mostrarMembros(Equipe equipe, String meuUid, Context ctx, int position) {
        if (equipe.membros == null || equipe.membros.isEmpty()) return;
        FirebaseFirestore db = FirebaseFirestore.getInstance();
        List<String> uids = new ArrayList<>(equipe.membros);
        Map<String, String> nomes = new HashMap<>();
        int[] loaded = {0};
        boolean souLider = meuUid.equals(equipe.liderId);

        for (String uid : uids) {
            db.collection("usuarios").document(uid).get().addOnSuccessListener(doc -> {
                String nome = doc.getString("nome");
                nomes.put(uid, nome != null ? nome : "Jogador");
                loaded[0]++;
                if (loaded[0] == uids.size()) exibirDialogMembros(equipe, uids, nomes, souLider, meuUid, ctx, db, position);
            });
        }
    }

    private void exibirDialogMembros(Equipe equipe, List<String> uids,
                                     Map<String, String> nomes, boolean souLider,
                                     String meuUid, Context ctx,
                                     FirebaseFirestore db, int position) {
        LinearLayout layout = new LinearLayout(ctx);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(40, 24, 40, 16);

        for (String uid : uids) {
            String nome    = nomes.get(uid);
            boolean lider  = uid.equals(equipe.liderId);

            LinearLayout row = new LinearLayout(ctx);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(android.view.Gravity.CENTER_VERTICAL);

            TextView tv = new TextView(ctx);
            tv.setText((lider ? "👑 " : "• ") + nome);
            tv.setTextSize(15f);
            tv.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            row.addView(tv);

            // Botão "Remover" apenas para o líder e para membros que não são o líder
            if (souLider && !lider) {
                Button btnRemover = new Button(ctx);
                btnRemover.setText("Remover");
                btnRemover.setTextSize(11f);
                btnRemover.setOnClickListener(v -> {
                    new AlertDialog.Builder(ctx)
                        .setTitle("Remover membro")
                        .setMessage("Remover " + nome + " do time?")
                        .setPositiveButton("Remover", (d, w) -> {
                            equipe.membros.remove(uid);
                            com.example.idle.utils.EquipeHelper.sair(equipe.id, uid);
                            notifyItemChanged(position);
                            Toast.makeText(ctx, nome + " removido", Toast.LENGTH_SHORT).show();
                        })
                        .setNegativeButton("Cancelar", null).show();
                });
                row.addView(btnRemover);
            }

            layout.addView(row);
        }

        new AlertDialog.Builder(ctx)
                .setTitle("Membros — " + equipe.nomeEquipe)
                .setView(layout)
                .setPositiveButton("OK", null)
                .show();
    }

    /** Cria o chat do time apenas se ainda não existe um chat com esse equipeId */
    private void criarChatSeNaoExiste(Equipe equipe, Context ctx) {
        FirebaseFirestore db = FirebaseFirestore.getInstance();
        db.collection("conversas")
                .whereEqualTo("equipeId", equipe.id)
                .get()
                .addOnSuccessListener(query -> {
                    if (!query.isEmpty()) {
                        Toast.makeText(ctx, "Chat do time já existe!", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    // Cria o chat
                    Map<String, Object> conversa = new HashMap<>();
                    conversa.put("nomeGrupo",      equipe.nomeEquipe);
                    conversa.put("participantes",  new ArrayList<>(equipe.membros));
                    conversa.put("ultimaMensagem", "Equipe formada! Bem-vindos ao grupo.");
                    conversa.put("timestamp",      System.currentTimeMillis());
                    conversa.put("equipeId",       equipe.id);

                    db.collection("conversas").add(conversa)
                            .addOnSuccessListener(doc -> {
                                db.collection("equipes").document(equipe.id)
                                        .update("fechada", true);
                                Toast.makeText(ctx,
                                        "Chat \"" + equipe.nomeEquipe + "\" criado!",
                                        Toast.LENGTH_LONG).show();
                            });
                });
    }

    @Override public int getItemCount() { return lista.size(); }

    static class ViewHolder extends RecyclerView.ViewHolder {
        ImageView imageJogo;
        TextView  nomeEquipe, jogo, modo, quantidade;
        Button    btnEntrar, btnSair, btnVerMembros, btnCriarChat;

        ViewHolder(@NonNull View v) {
            super(v);
            imageJogo    = v.findViewById(R.id.imageJogo);
            nomeEquipe   = v.findViewById(R.id.textNomeEquipe);
            jogo         = v.findViewById(R.id.textJogo);
            modo         = v.findViewById(R.id.textModo);
            quantidade   = v.findViewById(R.id.textQuantidade);
            btnEntrar    = v.findViewById(R.id.btnEntrar);
            btnSair      = v.findViewById(R.id.btnSair);
            btnVerMembros = v.findViewById(R.id.btnVerMembros);
            btnCriarChat  = v.findViewById(R.id.btnCriarChat);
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
