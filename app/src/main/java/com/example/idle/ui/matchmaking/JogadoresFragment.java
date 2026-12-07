package com.example.idle.ui.matchmaking;

import android.app.AlertDialog;
import android.os.Bundle;
import android.view.*;
import android.widget.*;

import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.idle.R;
import com.example.idle.dados.modelo.Equipe;
import com.example.idle.dados.modelo.Notificacao;
import com.example.idle.dados.modelo.usuario;
import com.example.idle.utils.NotificacaoHelper;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.List;

public class JogadoresFragment extends Fragment {

    private LinearLayout  layoutStatusBusca;
    private TextView      textStatusProcura;
    private Button        btnPararProcurar, btnIrProcurar;

    private RecyclerView       recyclerCompletes, recyclerEquipes;
    private AdaptadorJogadores adapterCompletes;
    private AdaptadorEquipes   adapterEquipes;
    private List<usuario>  listaCompletes = new ArrayList<>();
    private List<Equipe>   listaEquipes   = new ArrayList<>();
    private TextView       labelCompletes;

    private ImageButton btnCriarEquipe;

    private FirebaseFirestore db;
    private String meuId;

    private String jogoFiltro = null;
    private String modoFiltro = null;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {

        View view = inflater.inflate(R.layout.fragment_jogadores, container, false);

        layoutStatusBusca = view.findViewById(R.id.layoutStatusBusca);
        textStatusProcura = view.findViewById(R.id.textStatusProcura);
        btnPararProcurar  = view.findViewById(R.id.btnPararProcurar);
        btnIrProcurar     = view.findViewById(R.id.btnIrProcurar);
        labelCompletes    = view.findViewById(R.id.labelCompletes);
        recyclerCompletes = view.findViewById(R.id.recyclerCompletes);
        recyclerEquipes   = view.findViewById(R.id.recyclerEquipes);
        btnCriarEquipe    = view.findViewById(R.id.btnCriarEquipe);

        recyclerCompletes.setLayoutManager(new LinearLayoutManager(getContext()));
        recyclerEquipes.setLayoutManager(new LinearLayoutManager(getContext()));

        db    = FirebaseFirestore.getInstance();
        meuId = FirebaseAuth.getInstance().getUid();

        adapterCompletes = new AdaptadorJogadores(listaCompletes, this::convidarJogador);
        adapterEquipes   = new AdaptadorEquipes(listaEquipes);
        recyclerCompletes.setAdapter(adapterCompletes);
        recyclerEquipes.setAdapter(adapterEquipes);

        btnIrProcurar.setOnClickListener(v ->
                requireActivity().getSupportFragmentManager()
                        .beginTransaction()
                        .replace(R.id.nav_host, new ProcurarTimeFragment())
                        .addToBackStack(null).commit());

        btnPararProcurar.setOnClickListener(v -> pararDeProcurar());

        btnCriarEquipe.setOnClickListener(v ->
                requireActivity().getSupportFragmentManager()
                        .beginTransaction()
                        .replace(R.id.nav_host, new CriarEquipeFragment())
                        .addToBackStack(null).commit());

        verificarConvitesRecebidos();
        return view;
    }

    @Override
    public void onResume() {
        super.onResume();
        verificarEstadoProcurando();
    }

    private void verificarEstadoProcurando() {
        db.collection("usuarios").document(meuId).get()
                .addOnSuccessListener(doc -> {
                    Boolean proc = doc.getBoolean("procurandoEquipe");
                    String  jogo = doc.getString("jogoQueEstouBuscando");
                    String  modo = doc.getString("modoProcurando");

                    if (Boolean.TRUE.equals(proc) && jogo != null && !jogo.isEmpty()) {
                        jogoFiltro = jogo;
                        modoFiltro = modo;
                        mostrarStatusAtivo(jogo, modo);
                    } else {
                        jogoFiltro = null;
                        modoFiltro = null;
                        layoutStatusBusca.setVisibility(View.GONE);
                        btnIrProcurar.setVisibility(View.VISIBLE);
                    }
                    carregarCompletes();
                    carregarEquipes();
                });
    }

    private void mostrarStatusAtivo(String jogo, String modo) {
        String t = "Procurando: " + jogo;
        if (modo != null && !modo.isEmpty()) t += "  —  " + modo;
        textStatusProcura.setText(t);
        layoutStatusBusca.setVisibility(View.VISIBLE);
        btnIrProcurar.setVisibility(View.GONE);
    }

    private void pararDeProcurar() {
        db.collection("usuarios").document(meuId)
                .update("procurandoEquipe", false,
                        "jogoQueEstouBuscando", "",
                        "modoProcurando", "")
                .addOnSuccessListener(u -> {
                    jogoFiltro = null;
                    modoFiltro = null;
                    layoutStatusBusca.setVisibility(View.GONE);
                    btnIrProcurar.setVisibility(View.VISIBLE);
                    carregarCompletes();
                    carregarEquipes();
                });
    }


    private void carregarCompletes() {
        db.collection("usuarios").whereEqualTo("procurandoEquipe", true).get()
                .addOnSuccessListener(q -> {
                    listaCompletes.clear();
                    for (var doc : q.getDocuments()) {
                        if (doc.getId().equals(meuId)) continue;
                        usuario u = doc.toObject(usuario.class);
                        if (u == null) continue;
                        u.uid = doc.getId();
                        if (jogoFiltro != null) {
                            if (!jogoFiltro.equals(u.jogoQueEstouBuscando)) continue;
                            if (modoFiltro != null && !modoFiltro.isEmpty()
                                    && !modoFiltro.equals(u.modoProcurando)) continue;
                        }
                        listaCompletes.add(u);
                    }
                    boolean vazio = listaCompletes.isEmpty();
                    labelCompletes.setVisibility(vazio ? View.GONE : View.VISIBLE);
                    recyclerCompletes.setVisibility(vazio ? View.GONE : View.VISIBLE);
                    adapterCompletes.notifyDataSetChanged();
                });
    }

    // ─── CORREÇÃO: não usa whereEqualTo("fechada",false) no Firestore ──────────
    // Documentos antigos não têm o campo "fechada", logo NÃO batem no filtro
    // e o usuário nunca via sua equipe na lista. Carregamos tudo e filtramos em memória.
    private void carregarEquipes() {
        db.collection("equipes").get()
                .addOnSuccessListener(q -> {
                    listaEquipes.clear();
                    for (var doc : q.getDocuments()) {
                        Equipe e = doc.toObject(Equipe.class);
                        if (e == null) continue;
                        e.id = doc.getId();

                        // Ignora times marcados como fechados
                        Boolean fechada = doc.getBoolean("fechada");
                        boolean souMembro = e.membros != null && e.membros.contains(meuId);
                        if (Boolean.TRUE.equals(fechada) && !souMembro) continue;

                        if (jogoFiltro != null && !jogoFiltro.equals(e.jogoNome)) continue;
                        if (modoFiltro != null && !modoFiltro.isEmpty()
                                && !modoFiltro.equals(e.modo)) continue;

                        listaEquipes.add(e);
                    }
                    adapterEquipes.notifyDataSetChanged();
                });
    }

    // ─── Convites ─────────────────────────────────────────────────────────────

    private void convidarJogador(usuario jogador) {
        // Pode-se liderar várias equipes: convida a partir de qualquer uma delas
        db.collection("equipes").whereEqualTo("liderId", meuId).get()
                .addOnSuccessListener(q -> {
                    if (!isAdded()) return;
                    List<com.google.firebase.firestore.DocumentSnapshot> minhas = new ArrayList<>();
                    for (var d : q.getDocuments()) {
                        List<String> m = (List<String>) d.get("membros");
                        Long max = d.getLong("maxJogadores");
                        boolean cheia = m != null && max != null && m.size() >= max;
                        if (!cheia && (m == null || !m.contains(jogador.uid))) minhas.add(d);
                    }
                    if (minhas.isEmpty()) {
                        Toast.makeText(getContext(),
                                "Você precisa liderar uma equipe com vaga para convidar",
                                Toast.LENGTH_SHORT).show();
                        return;
                    }
                    if (minhas.size() == 1) { confirmarConvite(jogador, minhas.get(0)); return; }
                    String[] nomes = new String[minhas.size()];
                    for (int i = 0; i < nomes.length; i++)
                        nomes[i] = minhas.get(i).getString("nomeEquipe") + " (" + minhas.get(i).getString("jogoNome") + ")";
                    new AlertDialog.Builder(requireContext())
                            .setTitle("Convidar " + jogador.nome + " para qual equipe?")
                            .setItems(nomes, (dlg, w) -> confirmarConvite(jogador, minhas.get(w)))
                            .setNegativeButton("Cancelar", null).show();
                });
    }

    private void confirmarConvite(usuario jogador, com.google.firebase.firestore.DocumentSnapshot doc) {
        String nomeEquipe = doc.getString("nomeEquipe");
        String jogoNome   = doc.getString("jogoNome");
        String equipeId   = doc.getId();
        new AlertDialog.Builder(requireContext())
                .setTitle("Convidar " + jogador.nome)
                .setMessage("Convidar para \"" + nomeEquipe + "\" (" + jogoNome + ")?")
                .setPositiveButton("Convidar", (d, w) -> enviarConvite(jogador, equipeId, nomeEquipe, jogoNome))
                .setNegativeButton("Cancelar", null).show();
    }

    private void enviarConvite(usuario jogador, String minhaEquipeId, String nomeEquipe, String jogoNome) {
        java.util.Map<String, Object> convite = new java.util.HashMap<>();
        convite.put("equipeId",   minhaEquipeId);
        convite.put("nomeEquipe", nomeEquipe);
        convite.put("jogoNome",   jogoNome);
        convite.put("liderId",    meuId);
        convite.put("timestamp",  System.currentTimeMillis());
        db.collection("usuarios").document(jogador.uid)
                .collection("convites").document(minhaEquipeId).set(convite)
                .addOnSuccessListener(u -> {
                        if (isAdded()) Toast.makeText(getContext(),
                                "Convite enviado para " + jogador.nome, Toast.LENGTH_SHORT).show();
                        db.collection("usuarios").document(meuId).get()
                                .addOnSuccessListener(doc -> NotificacaoHelper.criar(
                                        jogador.uid, Notificacao.TIPO_CONVITE_EQUIPE,
                                        meuId, doc.getString("nome"), doc.getString("foto"),
                                        minhaEquipeId, "convidou você para a equipe \"" + nomeEquipe + "\""));
                });
    }

    private void verificarConvitesRecebidos() {
        db.collection("usuarios").document(meuId).collection("convites").get()
                .addOnSuccessListener(q -> {
                    if (q.isEmpty() || !isAdded()) return;
                    var doc       = q.getDocuments().get(0);
                    String nomeEq = doc.getString("nomeEquipe");
                    String jogo   = doc.getString("jogoNome");
                    String eqId   = doc.getString("equipeId");
                    if (nomeEq == null) return;
                    new AlertDialog.Builder(requireContext())
                            .setTitle("Convite para equipe")
                            .setMessage("Você foi convidado para \"" + nomeEq + "\" — " + jogo)
                            .setPositiveButton("Aceitar", (d, w) -> aceitarConvite(eqId, doc.getId()))
                            .setNegativeButton("Recusar",  (d, w) -> recusarConvite(doc.getId()))
                            .setCancelable(false).show();
                });
    }

    private void aceitarConvite(String equipeId, String conviteId) {
        db.collection("usuarios").document(meuId)
                .collection("convites").document(conviteId).delete();
        {
            db.collection("equipes").document(equipeId).get().addOnSuccessListener(doc -> {
                if (!doc.exists()) return;
                List<String> membros = (List<String>) doc.get("membros");
                if (membros != null && membros.contains(meuId)) {
                    if (getContext() != null)
                        Toast.makeText(getContext(), "Você já está nesta equipe", Toast.LENGTH_SHORT).show();
                    return;
                }
                Long max = doc.getLong("maxJogadores");
                if (membros != null && max != null && membros.size() >= max) {
                    if (getContext() != null)
                        Toast.makeText(getContext(), "Equipe cheia", Toast.LENGTH_SHORT).show();
                    return;
                }
                com.example.idle.utils.EquipeHelper.entrar(equipeId, meuId, () -> {
                    if (isAdded()) {
                        Toast.makeText(getContext(), "Você entrou na equipe!", Toast.LENGTH_SHORT).show();
                        verificarEstadoProcurando();
                    }
                });
            });
        }
    }

    private void recusarConvite(String conviteId) {
        db.collection("usuarios").document(meuId)
                .collection("convites").document(conviteId).delete();
        Toast.makeText(getContext(), "Convite recusado", Toast.LENGTH_SHORT).show();
    }
}
