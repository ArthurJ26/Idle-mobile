package com.example.idle.ui.comunidade;

import android.app.AlertDialog;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.text.TextUtils;
import android.util.Base64;
import android.view.*;
import android.widget.*;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.idle.R;
import com.example.idle.dados.modelo.Avaliacao;
import com.example.idle.dados.modelo.Comentario;
import com.example.idle.dados.modelo.Denuncia;
import com.example.idle.dados.modelo.Notificacao;
import com.example.idle.utils.NotificacaoHelper;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;

import java.util.*;

public class AdaptadorComunidade
        extends RecyclerView.Adapter<AdaptadorComunidade.ViewHolder> {

    public interface OnPerfilClick { void onClick(String userId); }

    private List<Avaliacao> lista;
    private OnPerfilClick perfilCallback;

    public AdaptadorComunidade(List<Avaliacao> lista, OnPerfilClick perfilCallback) {
        this.lista = lista;
        this.perfilCallback = perfilCallback;
    }

    @NonNull @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_post_comunidade, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder h, int position) {
        Avaliacao a = lista.get(position);
        String uid  = FirebaseAuth.getInstance().getUid();

        h.nomeUsuario.setText(a.nomeUsuario);
        h.nomeJogo.setText(a.jogoNome);
        h.texto.setText(a.texto);
        h.ratingBar.setRating(a.nota);
        h.textCurtidas.setText(a.curtidas + " curtidas");

        boolean jaCurtiu = a.usuariosCurtiram != null && a.usuariosCurtiram.contains(uid);
        h.btnCurtir.setText(jaCurtiu ? "Remover curtida" : "Curtir");

        if (a.jogoCapa != null && !a.jogoCapa.isEmpty())
            Glide.with(h.itemView).load(normalizarCapa(a.jogoCapa)).into(h.imageJogo);

        // Busca a foto ATUAL do perfil do usuário no Firestore
        h.imageUsuario.setImageResource(android.R.drawable.sym_def_app_icon);
        if (a.userId != null && !a.userId.isEmpty()) {
            FirebaseFirestore.getInstance()
                    .collection("usuarios").document(a.userId).get()
                    .addOnSuccessListener(doc -> {
                        String foto = doc.getString("foto");
                        if (foto != null && !foto.isEmpty()) {
                            Bitmap bmp = base64ToBitmap(foto);
                            if (bmp != null) h.imageUsuario.setImageBitmap(bmp);
                        }
                    });
        }

        // Clique no nome/foto → abre perfil
        View.OnClickListener abrirPerfil = v -> {
            if (a.userId != null && perfilCallback != null) perfilCallback.onClick(a.userId);
        };
        h.imageUsuario.setOnClickListener(abrirPerfil);
        h.nomeUsuario.setOnClickListener(abrirPerfil);

        // Curtir avaliação
        h.btnCurtir.setOnClickListener(v -> curtirAvaliacao(a, h, uid));

        // Contar e exibir comentários
        carregarQtdComentarios(a.id, h);

        // Ver comentários
        h.btnVerComentarios.setOnClickListener(v ->
                abrirDialogComentarios(a, h.itemView.getContext()));

        // Menu de opções (⋮) — Denunciar publicação
        boolean ehMinhaPublicacao = a.userId != null && a.userId.equals(uid);
        h.btnMais.setVisibility(ehMinhaPublicacao ? View.GONE : View.VISIBLE);
        h.btnMais.setOnClickListener(v -> abrirMenuOpcoes(a, h, uid, v));
    }

    // ─── Menu de opções da publicação (⋮) ─────────────────────────
    private void abrirMenuOpcoes(Avaliacao a, ViewHolder h, String uid, View anchor) {
        PopupMenu menu = new PopupMenu(anchor.getContext(), anchor);
        menu.getMenu().add("Denunciar publicação");
        menu.setOnMenuItemClickListener(item -> {
            if ("Denunciar publicação".equals(item.getTitle().toString())) {
                abrirDialogDenuncia(a, uid, anchor.getContext());
            }
            return true;
        });
        menu.show();
    }

    // ─── Registrar denúncia ────────────────────────────────────────
    private void abrirDialogDenuncia(Avaliacao a, String uid, Context ctx) {
        if (a.usuariosQueDenunciaram != null && a.usuariosQueDenunciaram.contains(uid)) {
            Toast.makeText(ctx, "Você já denunciou esta publicação.", Toast.LENGTH_SHORT).show();
            return;
        }

        String[] motivos = {
                "Spam ou propaganda",
                "Conteúdo ofensivo",
                "Discurso de ódio",
                "Conteúdo inadequado",
                "Outro motivo"
        };

        new AlertDialog.Builder(ctx)
                .setTitle("Denunciar publicação")
                .setItems(motivos, (dialog, which) ->
                        registrarDenuncia(a, uid, motivos[which], ctx))
                .setNegativeButton("Cancelar", null)
                .show();
    }

    private void registrarDenuncia(Avaliacao a, String uid, String motivo, Context ctx) {
        FirebaseFirestore db = FirebaseFirestore.getInstance();

        db.collection("usuarios").document(uid).get()
                .addOnSuccessListener(meuDoc -> {
                    Denuncia d = new Denuncia();
                    d.avaliacaoId      = a.id;
                    d.avaliacaoTexto   = a.texto;
                    d.jogoNome         = a.jogoNome;
                    d.autorId          = a.userId;
                    d.autorNome        = a.nomeUsuario;
                    d.denuncianteId    = uid;
                    d.denuncianteNome  = meuDoc.getString("nome");
                    d.motivo           = motivo;
                    d.status           = "pendente";
                    d.timestamp        = System.currentTimeMillis();

                    db.collection("denuncias").add(d)
                            .addOnSuccessListener(ref -> {
                                if (a.usuariosQueDenunciaram == null)
                                    a.usuariosQueDenunciaram = new ArrayList<>();
                                a.usuariosQueDenunciaram.add(uid);
                                db.collection("avaliacoes").document(a.id)
                                        .update("usuariosQueDenunciaram", a.usuariosQueDenunciaram);
                                Toast.makeText(ctx, "Denúncia registrada. Obrigado por avisar!",
                                        Toast.LENGTH_SHORT).show();
                            })
                            .addOnFailureListener(e ->
                                    Toast.makeText(ctx, "Erro ao registrar denúncia",
                                            Toast.LENGTH_SHORT).show());
                });
    }

    // ─── Curtir avaliação ─────────────────────────────────────────
    private void curtirAvaliacao(Avaliacao a, ViewHolder h, String uid) {
        if (a.usuariosCurtiram == null) a.usuariosCurtiram = new ArrayList<>();
        boolean curtiu = a.usuariosCurtiram.contains(uid);
        if (curtiu) {
            a.usuariosCurtiram.remove(uid);
            if (a.curtidas > 0) a.curtidas--;
            h.btnCurtir.setText("Curtir");
        } else {
            a.usuariosCurtiram.add(uid);
            a.curtidas++;
            h.btnCurtir.setText("Remover curtida");
            notificarCurtidaPost(a, uid);
        }
        h.textCurtidas.setText(a.curtidas + " curtidas");
        FirebaseFirestore.getInstance().collection("avaliacoes").document(a.id)
                .update("curtidas", a.curtidas, "usuariosCurtiram", a.usuariosCurtiram);
    }

    private void notificarCurtidaPost(Avaliacao a, String uid) {
        FirebaseFirestore.getInstance().collection("usuarios").document(uid).get()
                .addOnSuccessListener(doc -> NotificacaoHelper.criar(
                        a.userId, Notificacao.TIPO_CURTIDA_POST,
                        uid, doc.getString("nome"), doc.getString("foto"),
                        a.id, "curtiu sua avaliação de " + a.jogoNome));
    }

    // ─── Contar comentários ───────────────────────────────────────
    private void carregarQtdComentarios(String avaliacaoId, ViewHolder h) {
        FirebaseFirestore.getInstance()
                .collection("avaliacoes").document(avaliacaoId)
                .collection("comentarios").get()
                .addOnSuccessListener(q ->
                        h.textQtdComentarios.setText(q.size() > 0 ? "(" + q.size() + ")" : ""));
    }

    // ─── Dialog de comentários ────────────────────────────────────
    private void abrirDialogComentarios(Avaliacao avaliacao, Context ctx) {
        String uid     = FirebaseAuth.getInstance().getUid();
        FirebaseFirestore db = FirebaseFirestore.getInstance();

        // Layout do dialog
        LinearLayout layout = new LinearLayout(ctx);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(32, 24, 32, 16);

        // Área scrollável para os comentários
        ScrollView scrollView = new ScrollView(ctx);
        scrollView.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 600));

        LinearLayout listaLayout = new LinearLayout(ctx);
        listaLayout.setOrientation(LinearLayout.VERTICAL);
        scrollView.addView(listaLayout);
        layout.addView(scrollView);

        // Campo para novo comentário
        EditText editComentario = new EditText(ctx);
        editComentario.setHint("Escreva um comentário...");
        editComentario.setMaxLines(3);
        LinearLayout.LayoutParams lpEdit = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lpEdit.topMargin = 24;
        editComentario.setLayoutParams(lpEdit);
        layout.addView(editComentario);

        // Carrega comentários existentes
        carregarComentarios(db, avaliacao.id, listaLayout, ctx, uid);

        AlertDialog dialog = new AlertDialog.Builder(ctx)
                .setTitle("Comentários")
                .setView(layout)
                .setPositiveButton("Comentar", null)
                .setNegativeButton("Fechar", null)
                .create();

        dialog.setOnShowListener(d -> {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
                String texto = editComentario.getText().toString().trim();
                if (TextUtils.isEmpty(texto)) return;

                db.collection("usuarios").document(uid).get()
                        .addOnSuccessListener(doc -> {
                            Comentario c = new Comentario();
                            c.userId       = uid;
                            c.nomeUsuario  = doc.getString("nome");
                            c.fotoUsuario  = doc.getString("foto");
                            c.texto        = texto;
                            c.timestamp    = System.currentTimeMillis();
                            c.curtidas     = 0;

                            db.collection("avaliacoes").document(avaliacao.id)
                                    .collection("comentarios").add(c)
                                    .addOnSuccessListener(ref -> {
                                        editComentario.setText("");
                                        listaLayout.removeAllViews();
                                        carregarComentarios(db, avaliacao.id, listaLayout, ctx, uid);
                                        NotificacaoHelper.criar(
                                                avaliacao.userId, Notificacao.TIPO_COMENTARIO,
                                                uid, c.nomeUsuario, c.fotoUsuario,
                                                avaliacao.id, "comentou na sua avaliação de " + avaliacao.jogoNome);
                                    });
                        });
            });
        });

        dialog.show();
    }

    private void carregarComentarios(FirebaseFirestore db, String avaliacaoId,
                                     LinearLayout container, Context ctx, String meuUid) {
        db.collection("avaliacoes").document(avaliacaoId)
                .collection("comentarios")
                .orderBy("timestamp", Query.Direction.DESCENDING)
                .limit(20)
                .get()
                .addOnSuccessListener(query -> {
                    container.removeAllViews();
                    if (query.isEmpty()) {
                        TextView vazio = new TextView(ctx);
                        vazio.setText("Nenhum comentário ainda.");
                        vazio.setTextColor(0xFF888888);
                        container.addView(vazio);
                        return;
                    }
                    for (var doc : query.getDocuments()) {
                        Comentario c = doc.toObject(Comentario.class);
                        if (c == null) continue;
                        c.id = doc.getId();
                        container.addView(criarViewComentario(c, db, avaliacaoId, ctx, meuUid, container));
                    }
                });
    }

    private View criarViewComentario(Comentario c, FirebaseFirestore db,
                                     String avaliacaoId, Context ctx,
                                     String meuUid, LinearLayout container) {
        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.VERTICAL);
        row.setPadding(0, 12, 0, 12);

        // Nome (clicável → perfil)
        TextView tvNome = new TextView(ctx);
        tvNome.setText(c.nomeUsuario != null ? c.nomeUsuario : "Jogador");
        tvNome.setTextColor(0xFF1565C0);
        tvNome.setTextSize(14f);
        tvNome.setPaintFlags(tvNome.getPaintFlags() | android.graphics.Paint.UNDERLINE_TEXT_FLAG);
        tvNome.setOnClickListener(v -> {
            if (perfilCallback != null && c.userId != null) perfilCallback.onClick(c.userId);
        });
        row.addView(tvNome);

        // Texto
        TextView tvTexto = new TextView(ctx);
        tvTexto.setText(c.texto);
        tvTexto.setTextSize(14f);
        tvTexto.setTextColor(0xFF222222);
        row.addView(tvTexto);

        // Curtir comentário
        LinearLayout rowAcao = new LinearLayout(ctx);
        rowAcao.setOrientation(LinearLayout.HORIZONTAL);

        boolean jaCurtiu = c.usuariosCurtiram != null && c.usuariosCurtiram.contains(meuUid);
        Button btnCurtirC = new Button(ctx);
        btnCurtirC.setText(jaCurtiu ? "♥ " + c.curtidas : "♡ " + c.curtidas);
        btnCurtirC.setTextSize(12f);
        btnCurtirC.setOnClickListener(v -> {
            if (c.usuariosCurtiram == null) c.usuariosCurtiram = new ArrayList<>();
            boolean jaCurtiu2 = c.usuariosCurtiram.contains(meuUid);
            if (jaCurtiu2) {
                // Descurtir
                c.usuariosCurtiram.remove(meuUid);
                if (c.curtidas > 0) c.curtidas--;
                btnCurtirC.setText("♡ " + c.curtidas);
            } else {
                // Curtir
                c.usuariosCurtiram.add(meuUid);
                c.curtidas++;
                btnCurtirC.setText("♥ " + c.curtidas);
                db.collection("usuarios").document(meuUid).get()
                        .addOnSuccessListener(doc -> NotificacaoHelper.criar(
                                c.userId, Notificacao.TIPO_CURTIDA_COMENTARIO,
                                meuUid, doc.getString("nome"), doc.getString("foto"),
                                avaliacaoId, "curtiu seu comentário"));
            }
            db.collection("avaliacoes").document(avaliacaoId)
                    .collection("comentarios").document(c.id)
                    .update("curtidas", c.curtidas, "usuariosCurtiram", c.usuariosCurtiram);
        });
        rowAcao.addView(btnCurtirC);
        row.addView(rowAcao);

        // Divisor
        View div = new View(ctx);
        div.setBackgroundColor(0xFFEEEEEE);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 1);
        lp.topMargin = 8;
        div.setLayoutParams(lp);
        row.addView(div);

        return row;
    }

    @Override public int getItemCount() { return lista.size(); }

    static class ViewHolder extends RecyclerView.ViewHolder {
        ImageView imageUsuario, imageJogo;
        TextView  nomeUsuario, nomeJogo, texto, textCurtidas, textQtdComentarios;
        RatingBar ratingBar;
        Button    btnCurtir, btnVerComentarios;
        ImageButton btnMais;

        ViewHolder(@NonNull View v) {
            super(v);
            imageUsuario        = v.findViewById(R.id.imageUsuario);
            imageJogo           = v.findViewById(R.id.imageJogo);
            nomeUsuario         = v.findViewById(R.id.textNomeUsuario);
            nomeJogo            = v.findViewById(R.id.textNomeJogo);
            texto               = v.findViewById(R.id.textComentario);
            textCurtidas        = v.findViewById(R.id.textCurtidas);
            textQtdComentarios  = v.findViewById(R.id.textQtdComentarios);
            ratingBar           = v.findViewById(R.id.ratingBar);
            btnCurtir           = v.findViewById(R.id.btnCurtir);
            btnVerComentarios   = v.findViewById(R.id.btnVerComentarios);
            btnMais             = v.findViewById(R.id.btnMais);
        }
    }

    private Bitmap base64ToBitmap(String b64) {
        try { byte[] b = Base64.decode(b64, Base64.DEFAULT);
              return BitmapFactory.decodeByteArray(b, 0, b.length);
        } catch (Exception e) { return null; }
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
