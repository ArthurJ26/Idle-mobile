package com.example.idle.ui.avaliacoes;

import android.os.Bundle;
import android.view.*;
import android.widget.Toast;

import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.idle.R;
import com.example.idle.dados.modelo.Avaliacao;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;

import java.util.ArrayList;
import java.util.List;

public class MinhasAvaliacoesFragment extends Fragment {

    private RecyclerView         recycler;
    private AdaptadorAvaliacoes  adapter;
    private List<Avaliacao>      lista = new ArrayList<>();
    private ListenerRegistration listener;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {

        View view = inflater.inflate(R.layout.fragment_minhas_avaliacoes, container, false);

        recycler = view.findViewById(R.id.recyclerAvaliacoes);
        recycler.setLayoutManager(new LinearLayoutManager(getContext()));
        adapter = new AdaptadorAvaliacoes(lista);
        recycler.setAdapter(adapter);

        carregarAvaliacoes();
        return view;
    }

    private void carregarAvaliacoes() {
        String uid = FirebaseAuth.getInstance().getUid();

        // CORREÇÃO do "failed_precondition":
        // whereEqualTo("userId") + orderBy("timestamp") em campos diferentes
        // exige índice composto no Firestore. Solução: remover o orderBy da query
        // e ordenar localmente em memória após o fetch.
        listener = FirebaseFirestore.getInstance()
                .collection("avaliacoes")
                .whereEqualTo("userId", uid)
                .addSnapshotListener((query, error) -> {

                    if (error != null) {
                        // Exibe apenas no logcat — não mostra toast de erro para o usuário
                        android.util.Log.e("MinhasAvaliacoes", "Erro: " + error.getMessage());
                        return;
                    }
                    if (query == null) return;

                    lista.clear();
                    for (var doc : query.getDocuments()) {
                        Avaliacao a = doc.toObject(Avaliacao.class);
                        if (a != null) { a.id = doc.getId(); lista.add(a); }
                    }

                    // Ordena pela mais recente em memória
                    lista.sort((a, b) -> Long.compare(b.timestamp, a.timestamp));
                    adapter.notifyDataSetChanged();

                    if (lista.isEmpty())
                        Toast.makeText(getContext(), "Nenhuma avaliação ainda",
                                Toast.LENGTH_SHORT).show();
                });
    }

    @Override public void onDestroyView() {
        super.onDestroyView();
        if (listener != null) listener.remove();
    }
}
