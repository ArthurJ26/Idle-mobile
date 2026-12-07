package com.example.idle.ui.notificacoes;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.idle.R;
import com.example.idle.dados.modelo.Notificacao;
import com.example.idle.ui.comunidade.ComunidadeFragment;
import com.example.idle.ui.matchmaking.JogadoresFragment;
import com.example.idle.ui.perfil.ListaAmigosFragment;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Query;

import java.util.ArrayList;
import java.util.List;

/**
 * Tela de notificações — caso de uso "Notificar Interações".
 * Mostra em tempo real as interações recebidas (curtidas, comentários,
 * pedidos de amizade e convites de equipe) e permite marcar como lidas.
 */
public class NotificacoesFragment extends Fragment {

    private RecyclerView recycler;
    private TextView textVazio, btnMarcarTodasLidas;

    private AdaptadorNotificacoes adapter;
    private final List<Notificacao> lista = new ArrayList<>();

    private FirebaseFirestore db;
    private String uid;
    private ListenerRegistration listener;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_notificacoes, container, false);

        recycler             = view.findViewById(R.id.recyclerNotificacoes);
        textVazio            = view.findViewById(R.id.textVazio);
        btnMarcarTodasLidas  = view.findViewById(R.id.btnMarcarTodasLidas);

        db  = FirebaseFirestore.getInstance();
        uid = FirebaseAuth.getInstance().getUid();

        recycler.setLayoutManager(new LinearLayoutManager(getContext()));
        adapter = new AdaptadorNotificacoes(lista, this::abrirNotificacao);
        recycler.setAdapter(adapter);

        btnMarcarTodasLidas.setOnClickListener(v -> marcarTodasComoLidas());

        escutarNotificacoes();

        return view;
    }

    private void escutarNotificacoes() {
        if (uid == null) return;
        listener = db.collection("usuarios").document(uid)
                .collection("notificacoes")
                .orderBy("timestamp", Query.Direction.DESCENDING)
                .limit(50)
                .addSnapshotListener((query, error) -> {
                    if (error != null || query == null || !isAdded() || getView() == null) return;

                    lista.clear();
                    for (var doc : query.getDocuments()) {
                        try {
                            Notificacao n = doc.toObject(Notificacao.class);
                            if (n != null) {
                                n.id = doc.getId();
                                lista.add(n);
                            }
                        } catch (Exception ignored) {}
                    }
                    adapter.notifyDataSetChanged();
                    textVazio.setVisibility(lista.isEmpty() ? View.VISIBLE : View.GONE);
                });
    }

    private void abrirNotificacao(Notificacao n) {
        // Marca como lida
        if (!n.lida && n.id != null) {
            db.collection("usuarios").document(uid)
                    .collection("notificacoes").document(n.id)
                    .update("lida", true);
        }

        Fragment destino;
        switch (n.tipo != null ? n.tipo : "") {
            case Notificacao.TIPO_PEDIDO_AMIZADE:
            case Notificacao.TIPO_AMIZADE_ACEITA:
                destino = new ListaAmigosFragment();
                break;
            case Notificacao.TIPO_CONVITE_EQUIPE:
                destino = new JogadoresFragment();
                break;
            default: // curtida/comentário em post → volta para o feed da comunidade
                destino = new ComunidadeFragment();
                break;
        }

        if (!isAdded()) return;
        requireActivity().getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.nav_host, destino)
                .addToBackStack(null)
                .commit();
    }

    private void marcarTodasComoLidas() {
        if (uid == null) return;
        for (Notificacao n : lista) {
            if (!n.lida && n.id != null) {
                db.collection("usuarios").document(uid)
                        .collection("notificacoes").document(n.id)
                        .update("lida", true);
            }
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (listener != null) listener.remove();
    }
}
