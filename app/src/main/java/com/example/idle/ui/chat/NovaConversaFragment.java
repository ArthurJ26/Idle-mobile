package com.example.idle.ui.chat;

import android.os.Bundle;
import android.view.*;
import android.widget.*;

import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.*;

import com.example.idle.R;
import com.example.idle.dados.modelo.Amigo;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.*;

public class NovaConversaFragment extends Fragment {

    private RecyclerView recycler;
    private EditText editNomeGrupo;
    private TextView labelNomeGrupo;
    private List<Amigo> lista = new ArrayList<>();
    private List<Amigo> selecionados = new ArrayList<>();

    private FirebaseFirestore db;
    private String userId;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {

        View view = inflater.inflate(R.layout.fragment_nova_conversa, container, false);

        recycler = view.findViewById(R.id.recyclerAmigos);
        editNomeGrupo = view.findViewById(R.id.editNomeGrupo);
        labelNomeGrupo = view.findViewById(R.id.labelNomeGrupo);

        recycler.setLayoutManager(new LinearLayoutManager(getContext()));

        db = FirebaseFirestore.getInstance();
        userId = FirebaseAuth.getInstance().getUid();

        AdaptadorSelecaoAmigos adapter = new AdaptadorSelecaoAmigos(lista, selecionados, () -> {
            // Mostra campo de nome de grupo quando 2+ amigos selecionados
            boolean isGrupo = selecionados.size() >= 2;
            labelNomeGrupo.setVisibility(isGrupo ? View.VISIBLE : View.GONE);
            editNomeGrupo.setVisibility(isGrupo ? View.VISIBLE : View.GONE);
        });

        recycler.setAdapter(adapter);

        carregarAmigos();

        view.findViewById(R.id.btnCriar).setOnClickListener(v -> criarConversa());

        return view;
    }

    private void carregarAmigos() {

        db.collection("usuarios")
                .document(userId)
                .collection("amigos")
                .get()
                .addOnSuccessListener(query -> {
                    lista.clear();
                    for (var doc : query) {
                        Amigo a = doc.toObject(Amigo.class);
                        if (a != null) lista.add(a);
                    }
                    recycler.getAdapter().notifyDataSetChanged();
                })
                .addOnFailureListener(e ->
                        Toast.makeText(getContext(), "Erro ao carregar amigos", Toast.LENGTH_SHORT).show()
                );
    }

    private void criarConversa() {

        if (selecionados.isEmpty()) {
            Toast.makeText(getContext(), "Selecione pelo menos um amigo", Toast.LENGTH_SHORT).show();
            return;
        }

        List<String> participantes = new ArrayList<>();
        participantes.add(userId);
        for (Amigo a : selecionados) participantes.add(a.id);

        boolean isGrupo = selecionados.size() >= 2;
        String nomeGrupo;

        if (isGrupo) {
            nomeGrupo = editNomeGrupo.getText().toString().trim();
            if (nomeGrupo.isEmpty()) {
                Toast.makeText(getContext(), "Digite um nome para o grupo", Toast.LENGTH_SHORT).show();
                return;
            }
        } else {
            nomeGrupo = "Chat"; // individual
        }

        // Verificar se já existe conversa individual com esse amigo
        if (!isGrupo) {
            verificarConversaExistente(participantes, selecionados.get(0).nome, nomeGrupo);
        } else {
            criarNovaConversa(participantes, nomeGrupo);
        }
    }

    private void verificarConversaExistente(List<String> participantes, String nomeAmigo, String nomeGrupo) {

        String amigoId = selecionados.get(0).id;

        db.collection("conversas")
                .whereArrayContains("participantes", userId)
                .get()
                .addOnSuccessListener(query -> {

                    for (var doc : query.getDocuments()) {
                        List<String> parts = (List<String>) doc.get("participantes");
                        String ng = doc.getString("nomeGrupo");

                        if (parts != null && parts.size() == 2
                                && parts.contains(amigoId)
                                && (ng == null || ng.equals("Chat"))) {

                            // Já existe — abre diretamente
                            abrirChat(doc.getId());
                            return;
                        }
                    }

                    // Não existe — cria nova
                    criarNovaConversa(participantes, nomeGrupo);
                });
    }

    private void criarNovaConversa(List<String> participantes, String nomeGrupo) {

        Map<String, Object> conversa = new HashMap<>();
        conversa.put("participantes", participantes);
        conversa.put("nomeGrupo", nomeGrupo);
        conversa.put("ultimaMensagem", "");
        conversa.put("timestamp", System.currentTimeMillis());

        db.collection("conversas")
                .add(conversa)
                .addOnSuccessListener(doc -> abrirChat(doc.getId()))
                .addOnFailureListener(e ->
                        Toast.makeText(getContext(), "Erro ao criar conversa", Toast.LENGTH_SHORT).show()
                );
    }

    private void abrirChat(String conversaId) {

        Bundle bundle = new Bundle();
        bundle.putString("conversaId", conversaId);

        ChatFragment chat = new ChatFragment();
        chat.setArguments(bundle);

        requireActivity().getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.nav_host, chat)
                .addToBackStack(null)
                .commit();
    }
}
