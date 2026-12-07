package com.example.idle.ui.comunidade;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.util.Base64;
import android.view.*;
import android.widget.*;

import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.idle.R;
import com.example.idle.dados.modelo.Amigo;
import com.example.idle.dados.modelo.Avaliacao;
import com.example.idle.dados.remoto.steam.ClienteSteam;
import com.example.idle.dados.remoto.steam.RespostaSteam;
import com.example.idle.dados.remoto.steam.RespostaSteamConquistas;
import com.example.idle.dados.remoto.steam.ServicoSteam;
import com.example.idle.ui.avaliacoes.AdaptadorAvaliacoes;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class PerfilJogadorFragment extends Fragment {

    private ImageView    imagePerfil;
    private TextView     textNome, textBio;
    private Button       btnAdicionarAmigo;
    private RecyclerView recyclerAvaliacoes;

    // Steam
    private TextView     textSteamVazio;
    private TextView     labelJogosSteam, labelConquistas;
    private android.widget.HorizontalScrollView layoutJogosSteam;
    private LinearLayout layoutJogosInner, layoutConquistas;

    private FirebaseFirestore db;
    private String meuId, jogadorId;

    private List<Avaliacao>    listaAvaliacoes  = new ArrayList<>();
    private AdaptadorAvaliacoes adapterAvaliacoes;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {

        View view = inflater.inflate(R.layout.fragment_perfil_jogador, container, false);

        imagePerfil        = view.findViewById(R.id.imagePerfil);
        textNome           = view.findViewById(R.id.textNome);
        textBio            = view.findViewById(R.id.textBio);
        btnAdicionarAmigo  = view.findViewById(R.id.btnAdicionarAmigo);
        recyclerAvaliacoes = view.findViewById(R.id.recyclerAvaliacoes);

        textSteamVazio   = view.findViewById(R.id.textSteamVazio);
        labelJogosSteam  = view.findViewById(R.id.labelJogosSteam);
        labelConquistas  = view.findViewById(R.id.labelConquistas);
        layoutJogosSteam = view.findViewById(R.id.layoutJogosSteam);
        layoutConquistas = view.findViewById(R.id.layoutConquistas);

        recyclerAvaliacoes.setLayoutManager(new LinearLayoutManager(getContext()));
        adapterAvaliacoes = new AdaptadorAvaliacoes(listaAvaliacoes);
        recyclerAvaliacoes.setAdapter(adapterAvaliacoes);

        db    = FirebaseFirestore.getInstance();
        meuId = FirebaseAuth.getInstance().getUid();

        if (getArguments() != null) jogadorId = getArguments().getString("userId");
        if (jogadorId == null) return view;

        carregarPerfil();
        carregarAvaliacoes();
        verificarAmizade();

        return view;
    }

    // ─── Perfil ───────────────────────────────────────────────────────────────

    private void carregarPerfil() {
        db.collection("usuarios").document(jogadorId).get()
                .addOnSuccessListener(doc -> {
                    if (!doc.exists()) return;

                    String nome   = doc.getString("nome");
                    String bio    = doc.getString("bio");
                    String avatar = doc.getString("foto");

                    textNome.setText(nome != null ? nome : "Jogador");
                    textBio.setText(bio  != null && !bio.isEmpty() ? bio : "");

                    if (avatar != null && !avatar.isEmpty()) {
                        Bitmap bmp = base64ToBitmap(avatar);
                        if (bmp != null) imagePerfil.setImageBitmap(bmp);
                    }

                    String steamId = doc.getString("steamId");
                    if (steamId != null && !steamId.isEmpty()) {
                        carregarSteam(steamId);
                    } else {
                        if (textSteamVazio != null)
                            textSteamVazio.setVisibility(View.VISIBLE);
                    }
                });
    }

    // ─── Avaliações ───────────────────────────────────────────────────────────

    private void carregarAvaliacoes() {
        db.collection("avaliacoes")
                .whereEqualTo("userId", jogadorId)
                .get()
                .addOnSuccessListener(query -> {
                    listaAvaliacoes.clear();
                    for (var doc : query.getDocuments()) {
                        Avaliacao a = doc.toObject(Avaliacao.class);
                        if (a != null) { a.id = doc.getId(); listaAvaliacoes.add(a); }
                    }
                    listaAvaliacoes.sort((a, b) -> Long.compare(b.timestamp, a.timestamp));
                    while (listaAvaliacoes.size() > 3)
                        listaAvaliacoes.remove(listaAvaliacoes.size() - 1);
                    adapterAvaliacoes.notifyDataSetChanged();
                });
    }

    // ─── Steam ────────────────────────────────────────────────────────────────
    // GetOwnedGames retorna TODOS os jogos do usuário; ordenamos por horas e
    // exibimos o top 3. As conquistas são buscadas nos 3 jogos mais jogados,
    // agregadas e ordenadas por data de desbloqueio (3 mais recentes no geral).

    private final List<RespostaSteamConquistas.Conquista> conquistasAgregadas = new ArrayList<>();
    private int chamadasConquistasPendentes = 0;

    private void carregarSteam(String steamId) {
        ServicoSteam servico = ClienteSteam.getClient().create(ServicoSteam.class);

        servico.getJogosUsuario(ClienteSteam.API_KEY, steamId, true)
                .enqueue(new Callback<RespostaSteam>() {
                    @Override
                    public void onResponse(Call<RespostaSteam> call,
                                           Response<RespostaSteam> resp) {
                        if (getContext() == null) return;

                        // 403 = chave de API inválida; 500 = steamId inexistente
                        if (!resp.isSuccessful()) {
                            mostrarSteamErro(resp.code() == 403
                                    ? "Steam: chave de API inválida (ClienteSteam.API_KEY)"
                                    : "Steam: erro " + resp.code() + " — verifique o Steam64 ID");
                            return;
                        }

                        if (resp.body() == null
                                || resp.body().response == null
                                || resp.body().response.games == null
                                || resp.body().response.games.isEmpty()) {
                            mostrarSteamErro("Steam: perfil privado ou sem jogos. " +
                                    "Em Privacidade da Steam, deixe 'Detalhes do jogo' público.");
                            return;
                        }

                        List<RespostaSteam.JogoSteam> jogos = resp.body().response.games;
                        jogos.sort((a, b) ->
                                Integer.compare(b.playtime_forever, a.playtime_forever));
                        List<RespostaSteam.JogoSteam> top3 =
                                jogos.subList(0, Math.min(3, jogos.size()));

                        exibirJogos(top3);
                        salvarCacheSteam(jogadorId, top3); // cache

                        // Busca conquistas dos 3 jogos e agrega as mais recentes
                        conquistasAgregadas.clear();
                        chamadasConquistasPendentes = top3.size();
                        for (RespostaSteam.JogoSteam jogo : top3)
                            carregarConquistas(servico, steamId, jogo.appid);
                    }

                    @Override
                    public void onFailure(Call<RespostaSteam> call, Throwable t) {
                        if (getContext() == null) return;
                        lerCacheSteam(jogadorId); // fallback offline
                    }
                });
    }

    private void mostrarSteamErro(String msg) {
        if (textSteamVazio != null) {
            textSteamVazio.setText(msg);
            textSteamVazio.setVisibility(View.VISIBLE);
        }
    }

    private void exibirJogos(List<RespostaSteam.JogoSteam> jogos) {
        if (getContext() == null) return;

        // Encontra o LinearLayout interno do HorizontalScrollView
        LinearLayout inner = requireView().findViewById(R.id.layoutJogosInner);
        if (inner == null) return;
        inner.removeAllViews();

        labelJogosSteam.setVisibility(View.VISIBLE);
        layoutJogosSteam.setVisibility(View.VISIBLE);
        if (textSteamVazio != null) textSteamVazio.setVisibility(View.GONE);

        int dpW  = (int) (110 * getResources().getDisplayMetrics().density);
        int dpH  = (int) (155 * getResources().getDisplayMetrics().density);
        int dpM  = (int) (10  * getResources().getDisplayMetrics().density);
        int dp4  = (int) (4   * getResources().getDisplayMetrics().density);

        for (RespostaSteam.JogoSteam jogo : jogos) {

            // Container vertical por jogo
            LinearLayout card = new LinearLayout(getContext());
            card.setOrientation(LinearLayout.VERTICAL);
            card.setGravity(android.view.Gravity.CENTER_HORIZONTAL);
            LinearLayout.LayoutParams cardLp =
                    new LinearLayout.LayoutParams(dpW, LinearLayout.LayoutParams.WRAP_CONTENT);
            cardLp.setMarginEnd(dpM);
            card.setLayoutParams(cardLp);

            // Capa do jogo via Steam CDN
            ImageView img = new ImageView(getContext());
            img.setLayoutParams(new LinearLayout.LayoutParams(dpW, dpH));
            img.setScaleType(ImageView.ScaleType.CENTER_CROP);
            img.setBackgroundColor(0xFFE0E0E0); // placeholder cinza enquanto carrega

            String coverUrl = "https://cdn.akamai.steamstatic.com/steam/apps/"
                    + jogo.appid + "/library_600x900.jpg";
            com.bumptech.glide.Glide.with(getContext())
                    .load(coverUrl)
                    .placeholder(android.R.drawable.ic_menu_gallery)
                    .into(img);
            card.addView(img);

            // Horas jogadas abaixo da capa
            int horas = jogo.playtime_forever / 60;
            TextView tvHoras = new TextView(getContext());
            tvHoras.setText(horas + "h jogadas");
            tvHoras.setTextSize(11f);
            tvHoras.setTextColor(0xFF757575);
            tvHoras.setGravity(android.view.Gravity.CENTER);
            LinearLayout.LayoutParams tvLp =
                    new LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT,
                            LinearLayout.LayoutParams.WRAP_CONTENT);
            tvLp.topMargin = dp4;
            tvHoras.setLayoutParams(tvLp);
            card.addView(tvHoras);

            inner.addView(card);
        }
    }

    private void carregarConquistas(ServicoSteam servico, String steamId, int appid) {
        servico.getConquistas(ClienteSteam.API_KEY, steamId, appid, "pt")
                .enqueue(new Callback<RespostaSteamConquistas>() {
                    @Override
                    public void onResponse(Call<RespostaSteamConquistas> call,
                                           Response<RespostaSteamConquistas> resp) {
                        // Alguns jogos não têm conquistas — resposta falha é normal
                        if (resp.isSuccessful()
                                && resp.body() != null
                                && resp.body().playerstats != null
                                && resp.body().playerstats.achievements != null) {
                            for (RespostaSteamConquistas.Conquista cq :
                                    resp.body().playerstats.achievements)
                                if (cq.achieved == 1) conquistasAgregadas.add(cq);
                        }
                        finalizarChamadaConquista();
                    }

                    @Override
                    public void onFailure(Call<RespostaSteamConquistas> call, Throwable t) {
                        finalizarChamadaConquista();
                    }
                });
    }

    /** Quando as 3 chamadas terminam, ordena tudo e exibe as 3 mais recentes */
    private void finalizarChamadaConquista() {
        chamadasConquistasPendentes--;
        if (chamadasConquistasPendentes > 0) return;
        if (getContext() == null || conquistasAgregadas.isEmpty()) return;

        conquistasAgregadas.sort((a, b) -> Long.compare(b.unlocktime, a.unlocktime));
        exibirConquistas(conquistasAgregadas.subList(0,
                Math.min(3, conquistasAgregadas.size())));
    }

    private void exibirConquistas(List<RespostaSteamConquistas.Conquista> conquistas) {
        if (getContext() == null || conquistas.isEmpty()) return;
        layoutConquistas.removeAllViews();
        labelConquistas.setVisibility(View.VISIBLE);
        layoutConquistas.setVisibility(View.VISIBLE);

        for (RespostaSteamConquistas.Conquista c : conquistas) {
            LinearLayout row = new LinearLayout(getContext());
            row.setOrientation(LinearLayout.VERTICAL);
            row.setPadding(0, 6, 0, 6);

            TextView tvNome = new TextView(getContext());
            tvNome.setText("🏆 " + (c.name != null ? c.name : c.apiname));
            tvNome.setTextSize(13f);
            tvNome.setTextColor(0xFF222222);
            row.addView(tvNome);

            if (c.description != null && !c.description.isEmpty()) {
                TextView tvDesc = new TextView(getContext());
                tvDesc.setText("   " + c.description);
                tvDesc.setTextSize(12f);
                tvDesc.setTextColor(0xFF888888);
                row.addView(tvDesc);
            }
            layoutConquistas.addView(row);
        }
    }

    // ─── Amizade ──────────────────────────────────────────────────────────────

    private void verificarAmizade() {
        if (meuId != null && meuId.equals(jogadorId)) {
            btnAdicionarAmigo.setVisibility(View.GONE);
            return;
        }
        db.collection("usuarios").document(jogadorId)
                .collection("amigos").document(meuId).get()
                .addOnSuccessListener(doc -> {
                    if (doc.exists()) {
                        btnAdicionarAmigo.setText("Já são amigos");
                        btnAdicionarAmigo.setEnabled(false);
                    } else {
                        btnAdicionarAmigo.setText("Adicionar amigo");
                        btnAdicionarAmigo.setEnabled(true);
                        btnAdicionarAmigo.setOnClickListener(v -> enviarPedido());
                    }
                });
    }

    private void enviarPedido() {
        db.collection("usuarios").document(meuId).get()
                .addOnSuccessListener(doc -> {
                    String meuNome  = doc.getString("nome");
                    String minhaFoto = doc.getString("foto");
                    Amigo eu = new Amigo(meuId, meuNome,
                            minhaFoto != null ? minhaFoto : "");

                    db.collection("usuarios").document(jogadorId)
                            .collection("pedidos").document(meuId).set(eu)
                            .addOnSuccessListener(u -> {
                                btnAdicionarAmigo.setText("Pedido enviado");
                                btnAdicionarAmigo.setEnabled(false);
                                Toast.makeText(getContext(), "Pedido enviado!",
                                        Toast.LENGTH_SHORT).show();
                            });
                });
    }

    private Bitmap base64ToBitmap(String b64) {
        try { byte[] b = Base64.decode(b64, Base64.DEFAULT);
              return BitmapFactory.decodeByteArray(b, 0, b.length);
        } catch (Exception e) { return null; }
    }
    // ── Cache Steam (Firestore/cache_steam/{userId}, TTL 7 dias) ──────────

    private void salvarCacheSteam(String uid, List<RespostaSteam.JogoSteam> jogos) {
        java.util.List<java.util.Map<String, Object>> raw = new java.util.ArrayList<>();
        for (RespostaSteam.JogoSteam j : jogos) {
            java.util.Map<String, Object> m = new java.util.HashMap<>();
            m.put("name", j.name != null ? j.name : "");
            m.put("playtime_forever", j.playtime_forever);
            raw.add(m);
        }
        java.util.Map<String, Object> doc = new java.util.HashMap<>();
        doc.put("jogos",     raw);
        doc.put("timestamp", System.currentTimeMillis());
        FirebaseFirestore.getInstance()
                .collection("cache_steam").document(uid).set(doc);
    }

    @SuppressWarnings("unchecked")
    private void lerCacheSteam(String uid) {
        long TTL = 7L * 24 * 60 * 60 * 1000;
        FirebaseFirestore.getInstance()
                .collection("cache_steam").document(uid).get()
                .addOnSuccessListener(doc -> {
                    if (getContext() == null || !doc.exists()) {
                        mostrarSteamErro("Steam: sem conexão com a API");
                        return;
                    }
                    java.util.List<java.util.Map<String, Object>> raw =
                            (java.util.List<java.util.Map<String, Object>>) doc.get("jogos");
                    if (raw == null || raw.isEmpty()) {
                        mostrarSteamErro("Steam: sem dados em cache");
                        return;
                    }
                    java.util.List<RespostaSteam.JogoSteam> jogos = new java.util.ArrayList<>();
                    for (java.util.Map<String, Object> m : raw) {
                        RespostaSteam.JogoSteam j = new RespostaSteam.JogoSteam();
                        j.name = (String) m.get("name");
                        Object pt = m.get("playtime_forever");
                        if (pt instanceof Long) j.playtime_forever = ((Long) pt).intValue();
                        jogos.add(j);
                    }
                    Long ts = doc.getLong("timestamp");
                    boolean expirado = ts == null || (System.currentTimeMillis() - ts) > TTL;
                    exibirJogos(jogos);
                    if (expirado && textSteamVazio != null) {
                        textSteamVazio.setText("Steam: dados salvos (offline)");
                        textSteamVazio.setVisibility(android.view.View.VISIBLE);
                    }
                })
                .addOnFailureListener(e -> mostrarSteamErro("Steam: sem conexão com a API"));
    }

}
