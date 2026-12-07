package com.example.idle.ui.chat;

import android.app.AlertDialog;
import android.graphics.*;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Base64;
import android.view.*;
import android.widget.*;

import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.idle.R;
import com.example.idle.dados.modelo.mensagem;
import com.example.idle.utils.StatusUsuario;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.*;

import java.util.*;

public class ChatFragment extends Fragment {

    private RecyclerView  recycler;
    private EditText      editMensagem;
    private ImageButton   btnEnviar;
    private TextView      btnOpcoes;
    private ImageView     imagePerfilTopo;
    private ImageView     badgeStatusTopo;
    private TextView      textNomeTopo;

    private List<mensagem>  lista   = new ArrayList<>();
    private AdaptadorMensagens adapter;

    private FirebaseFirestore db;
    private String userId, conversaId, equipeId;
    private List<String> participantesAtuais;

    private boolean isGrupo = false;
    private boolean isTime  = false;

    private ListenerRegistration listener;
    private StatusUsuario.Observador statusObservador;
    private TextView textStatusTopo;
    private String outroObservadoId;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_chat, container, false);

        recycler        = view.findViewById(R.id.recyclerMensagens);
        editMensagem    = view.findViewById(R.id.editMensagem);
        btnEnviar       = view.findViewById(R.id.btnEnviar);
        btnOpcoes       = view.findViewById(R.id.btnOpcoes);
        imagePerfilTopo = view.findViewById(R.id.imagePerfilTopo);
        badgeStatusTopo = view.findViewById(R.id.badgeStatusTopo);
        textNomeTopo    = view.findViewById(R.id.textNomeTopo);
        textStatusTopo  = view.findViewById(R.id.textStatusTopo);

        recycler.setLayoutManager(new LinearLayoutManager(getContext()));
        db     = FirebaseFirestore.getInstance();
        userId = FirebaseAuth.getInstance().getUid();

        if (getArguments() != null) conversaId = getArguments().getString("conversaId");
        if (conversaId == null || conversaId.isEmpty()) {
            Toast.makeText(getContext(), "Erro ao abrir conversa", Toast.LENGTH_SHORT).show();
            return view;
        }

        adapter = new AdaptadorMensagens(lista, userId, false);
        recycler.setAdapter(adapter);

        carregarDadosConversa();
        escutarMensagens();

        btnEnviar.setOnClickListener(v -> enviarMensagem());
        btnOpcoes.setOnClickListener(v -> mostrarOpcoes());

        return view;
    }

    private void carregarDadosConversa() {
        db.collection("conversas").document(conversaId).get()
                .addOnSuccessListener(doc -> {
                    if (!doc.exists()) return;
                    String nomeGrupo = doc.getString("nomeGrupo");
                    equipeId  = doc.getString("equipeId");
                    participantesAtuais = (List<String>) doc.get("participantes");

                    isTime  = equipeId != null && !equipeId.isEmpty();
                    isGrupo = !isTime && nomeGrupo != null && !nomeGrupo.isEmpty()
                            && !nomeGrupo.equals("Chat");

                    adapter.setIsGrupo(isGrupo || isTime);
                    btnOpcoes.setVisibility(View.VISIBLE);

                    if (isTime || isGrupo) {
                        textNomeTopo.setText(nomeGrupo != null ? nomeGrupo : "Grupo");
                        imagePerfilTopo.setImageResource(android.R.drawable.ic_menu_myplaces);
                        if (badgeStatusTopo != null) badgeStatusTopo.setVisibility(View.GONE);
                        if (textStatusTopo != null) textStatusTopo.setVisibility(View.GONE);
                    } else {
                        if (participantesAtuais == null) return;
                        String outroId = null;
                        for (String id : participantesAtuais)
                            if (!id.equals(userId)) { outroId = id; break; }
                        if (outroId != null) carregarUsuario(outroId);
                    }
                });
    }

    private void carregarUsuario(String outroId) {
        db.collection("usuarios").document(outroId).get()
                .addOnSuccessListener(doc -> {
                    if (!doc.exists()) return;
                    String nome = doc.getString("nome");
                    String foto = doc.getString("foto");
                    textNomeTopo.setText(nome != null ? nome : "Usuário");
                    if (foto != null && !foto.isEmpty()) {
                        Bitmap bmp = base64ToBitmap(foto);
                        if (bmp != null) imagePerfilTopo.setImageBitmap(bmp);
                    }
                });

        // Badge de status ao vivo (online/offline automático + não perturbe manual)
        if (outroId.equals(outroObservadoId) && statusObservador != null) return;
        if (statusObservador != null) statusObservador.parar();
        outroObservadoId = outroId;
        statusObservador = StatusUsuario.observar(outroId, badgeStatusTopo, textStatusTopo, true);
    }

    private void escutarMensagens() {
        listener = db.collection("conversas").document(conversaId)
                .collection("mensagens")
                .orderBy("timestamp", Query.Direction.ASCENDING)
                .addSnapshotListener((value, error) -> {
                    if (error != null || value == null) return;
                    lista.clear();
                    for (var doc : value.getDocuments()) {
                        mensagem msg = doc.toObject(mensagem.class);
                        if (msg != null) lista.add(msg);
                    }
                    adapter.notifyDataSetChanged();
                    if (!lista.isEmpty()) recycler.scrollToPosition(lista.size() - 1);
                });
    }

    private void enviarMensagem() {
        String texto = editMensagem.getText().toString().trim();
        if (TextUtils.isEmpty(texto)) return;

        mensagem msg   = new mensagem();
        msg.texto       = texto;
        msg.remetenteId = userId;
        msg.timestamp   = System.currentTimeMillis();
        editMensagem.setText("");

        db.collection("conversas").document(conversaId)
                .collection("mensagens").add(msg)
                .addOnSuccessListener(doc ->
                        db.collection("conversas").document(conversaId)
                                .update("ultimaMensagem", texto, "timestamp", msg.timestamp))
                .addOnFailureListener(e ->
                        Toast.makeText(getContext(), "Erro ao enviar", Toast.LENGTH_SHORT).show());
    }

    private void mostrarOpcoes() {
        if (isTime) {
            new AlertDialog.Builder(requireContext())
                    .setTitle("Opções")
                    .setItems(new String[]{"Ver integrantes", "Sair do time"}, (d, w) -> {
                        if (w == 0) verIntegrantes();
                        else sairDoTime();
                    })
                    .show();
        } else if (isGrupo) {
            new AlertDialog.Builder(requireContext())
                    .setTitle("Opções")
                    .setItems(new String[]{"Ver integrantes", "Sair do grupo"}, (d, w) -> {
                        if (w == 0) verIntegrantes();
                        else sairDoGrupo();
                    })
                    .show();
        } else {
            new AlertDialog.Builder(requireContext())
                    .setTitle("Opções")
                    .setItems(new String[]{"Apagar Conversa"}, (d, w) -> excluirConversa())
                    .show();
        }
    }

    /**
     * Ver integrantes — para times, reaproveita a lógica de "Ver Membros" da
     * tela Equipes (coroa no líder + botão remover se eu for o líder).
     * Para grupos comuns, mostra lista simples sem opção de remoção.
     */
    private void verIntegrantes() {
        db.collection("conversas").document(conversaId).get()
                .addOnSuccessListener(doc -> {
                    List<String> participantes = (List<String>) doc.get("participantes");
                    if (participantes == null || participantes.isEmpty()) {
                        Toast.makeText(getContext(), "Nenhum integrante encontrado", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    if (isTime && equipeId != null) {
                        // Busca liderId da equipe para exibir a coroa + permitir remoção
                        db.collection("equipes").document(equipeId).get()
                                .addOnSuccessListener(eqDoc -> {
                                    String liderId = eqDoc.getString("liderId");
                                    exibirDialogIntegrantes(participantes, liderId, true);
                                });
                    } else {
                        exibirDialogIntegrantes(participantes, null, false);
                    }
                });
    }

    private void exibirDialogIntegrantes(List<String> uids, String liderId, boolean isTimeParam) {
        Map<String, String> nomes = new HashMap<>();
        int[] loaded = {0};
        boolean souLider = liderId != null && liderId.equals(userId);

        for (String uid : uids) {
            db.collection("usuarios").document(uid).get().addOnSuccessListener(doc -> {
                String nome = doc.getString("nome");
                nomes.put(uid, nome != null ? nome : "Jogador");
                loaded[0]++;
                if (loaded[0] == uids.size())
                    montarDialogIntegrantes(uids, nomes, liderId, souLider, isTimeParam);
            });
        }
    }

    private void montarDialogIntegrantes(List<String> uids, Map<String, String> nomes,
                                         String liderId, boolean souLider, boolean isTimeParam) {
        if (getContext() == null) return;

        LinearLayout layout = new LinearLayout(requireContext());
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(40, 24, 40, 16);

        for (String uid : uids) {
            String nome  = nomes.get(uid);
            boolean lider = uid.equals(liderId);

            LinearLayout row = new LinearLayout(requireContext());
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(0, 8, 0, 8);

            TextView tv = new TextView(requireContext());
            tv.setText((lider ? "👑 " : "• ") + nome);
            tv.setTextSize(15f);
            tv.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            row.addView(tv);

            // Botão remover apenas para times, se eu for o líder e não for eu mesmo
            if (isTimeParam && souLider && !lider) {
                Button btnRemover = new Button(requireContext());
                btnRemover.setText("Remover");
                btnRemover.setTextSize(11f);
                btnRemover.setOnClickListener(v -> {
                    new AlertDialog.Builder(requireContext())
                            .setTitle("Remover integrante")
                            .setMessage("Remover " + nome + " do time?")
                            .setPositiveButton("Remover", (d, w) -> removerIntegranteTime(uid, nome))
                            .setNegativeButton("Cancelar", null).show();
                });
                row.addView(btnRemover);
            }

            layout.addView(row);
        }

        new AlertDialog.Builder(requireContext())
                .setTitle("Integrantes")
                .setView(layout)
                .setPositiveButton("Fechar", null)
                .show();
    }

    private void removerIntegranteTime(String uidRemover, String nome) {
        if (equipeId == null) return;

        // Remove da equipe
        db.collection("equipes").document(equipeId).get()
                .addOnSuccessListener(eqDoc -> {
                    List<String> membros = (List<String>) eqDoc.get("membros");
                    if (membros != null) {
                        membros.remove(uidRemover);
                        db.collection("equipes").document(equipeId)
                                .update("membros", membros);
                    }
                });
        db.collection("usuarios").document(uidRemover).update("equipeId", "");

        // Remove da conversa
        db.collection("conversas").document(conversaId).get()
                .addOnSuccessListener(doc -> {
                    List<String> participantes = (List<String>) doc.get("participantes");
                    if (participantes != null) {
                        participantes.remove(uidRemover);
                        db.collection("conversas").document(conversaId)
                                .update("participantes", participantes);
                    }
                });

        Toast.makeText(getContext(), nome + " removido do time", Toast.LENGTH_SHORT).show();
    }

    /** Sair do time: remove dos participantes da conversa E limpa equipeId do usuário */
    private void sairDoTime() {
        new AlertDialog.Builder(requireContext())
                .setTitle("Sair do time")
                .setMessage("Você será removido do time e do chat. Tem certeza?")
                .setPositiveButton("Sair", (d, w) ->
                        db.collection("conversas").document(conversaId).get()
                                .addOnSuccessListener(doc -> {
                                    List<String> participantes = (List<String>) doc.get("participantes");
                                    if (participantes != null) {
                                        participantes.remove(userId);
                                        db.collection("conversas").document(conversaId)
                                                .update("participantes", participantes);
                                    }
                                    if (equipeId != null && !equipeId.isEmpty()) {
                                        db.collection("equipes").document(equipeId).get()
                                                .addOnSuccessListener(eq -> {
                                                    List<String> membros = (List<String>) eq.get("membros");
                                                    if (membros != null) {
                                                        membros.remove(userId);
                                                        db.collection("equipes").document(equipeId)
                                                                .update("membros", membros);
                                                    }
                                                });
                                    }
                                    db.collection("usuarios").document(userId)
                                            .update("equipeId", "")
                                            .addOnSuccessListener(u -> {
                                                Toast.makeText(getContext(),
                                                        "Você saiu do time", Toast.LENGTH_SHORT).show();
                                                requireActivity().getSupportFragmentManager().popBackStack();
                                            });
                                }))
                .setNegativeButton("Cancelar", null).show();
    }

    private void sairDoGrupo() {
        new AlertDialog.Builder(requireContext())
                .setTitle("Sair do grupo")
                .setMessage("Tem certeza?")
                .setPositiveButton("Sair", (d, w) ->
                        db.collection("conversas").document(conversaId).get()
                                .addOnSuccessListener(doc -> {
                                    List<String> participantes = (List<String>) doc.get("participantes");
                                    if (participantes == null) return;
                                    participantes.remove(userId);
                                    db.collection("conversas").document(conversaId)
                                            .update("participantes", participantes)
                                            .addOnSuccessListener(u -> {
                                                Toast.makeText(getContext(), "Você saiu do grupo",
                                                        Toast.LENGTH_SHORT).show();
                                                requireActivity().getSupportFragmentManager().popBackStack();
                                            });
                                }))
                .setNegativeButton("Cancelar", null).show();
    }

    private void excluirConversa() {
        new AlertDialog.Builder(requireContext())
                .setTitle("Apagar Conversa")
                .setMessage("A conversa será removida apenas para você.")
                .setPositiveButton("Apagar", (d, w) ->
                        db.collection("conversas").document(conversaId).get()
                                .addOnSuccessListener(doc -> {
                                    List<String> excluiram = (List<String>) doc.get("excluiram");
                                    if (excluiram == null) excluiram = new ArrayList<>();
                                    excluiram.add(userId);
                                    db.collection("conversas").document(conversaId)
                                            .update("excluiram", excluiram)
                                            .addOnSuccessListener(u -> {
                                                Toast.makeText(getContext(), "Conversa apagada",
                                                        Toast.LENGTH_SHORT).show();
                                                requireActivity().getSupportFragmentManager().popBackStack();
                                            });
                                }))
                .setNegativeButton("Cancelar", null).show();
    }

    private Bitmap base64ToBitmap(String b64) {
        try { byte[] b = Base64.decode(b64, Base64.DEFAULT);
              return BitmapFactory.decodeByteArray(b, 0, b.length);
        } catch (Exception e) { return null; }
    }

    @Override public void onDestroyView() {
        super.onDestroyView();
        if (listener != null) listener.remove();
        if (statusObservador != null) statusObservador.parar();
        if (recycler  != null) recycler.setAdapter(null);
    }
}
