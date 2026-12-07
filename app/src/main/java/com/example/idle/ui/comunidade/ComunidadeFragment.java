package com.example.idle.ui.comunidade;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.*;
import android.widget.*;

import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.idle.R;
import com.example.idle.dados.modelo.Avaliacao;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;

import java.util.ArrayList;
import java.util.List;

public class ComunidadeFragment extends Fragment {

    private RecyclerView recycler;
    private Spinner spinnerFiltro;
    private EditText editBusca;

    private AdaptadorComunidade adapter;

    private List<Avaliacao> lista = new ArrayList<>();
    private List<Avaliacao> listaOriginal = new ArrayList<>();

    @Override
    public View onCreateView(LayoutInflater inflater,
                             ViewGroup container,
                             Bundle savedInstanceState) {

        View view = inflater.inflate(R.layout.fragment_comunidade, container, false);

        recycler = view.findViewById(R.id.recyclerPosts);
        spinnerFiltro = view.findViewById(R.id.spinnerFiltro);
        editBusca = view.findViewById(R.id.editBuscaJogo);

        recycler.setLayoutManager(new LinearLayoutManager(getContext()));

        adapter = new AdaptadorComunidade(lista, userId -> abrirPerfil(userId));
        recycler.setAdapter(adapter);

        ArrayAdapter<String> filtroAdapter = new ArrayAdapter<>(
                requireContext(),
                android.R.layout.simple_spinner_dropdown_item,
                new String[]{"Posts recentes", "Mais curtidos", "Essa semana"}
        );
        spinnerFiltro.setAdapter(filtroAdapter);

        spinnerFiltro.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View v, int position, long id) {
                carregarPosts(position);
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });

        editBusca.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void afterTextChanged(Editable s) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                filtrarJogos(s.toString());
            }
        });

        carregarPosts(0);

        return view;
    }

    private void carregarPosts(int filtro) {

        Query query;
        FirebaseFirestore db = FirebaseFirestore.getInstance();

        switch (filtro) {
            case 1: // Mais curtidos
                query = db.collection("avaliacoes")
                        .orderBy("curtidas", Query.Direction.DESCENDING);
                break;

            case 2: // Essa semana
                long umaSemanaAtras = System.currentTimeMillis() - (7L * 24 * 60 * 60 * 1000);
                query = db.collection("avaliacoes")
                        .whereGreaterThan("timestamp", umaSemanaAtras)
                        .orderBy("timestamp", Query.Direction.DESCENDING);
                break;

            default: // Mais recentes
                query = db.collection("avaliacoes")
                        .orderBy("timestamp", Query.Direction.DESCENDING);
                break;
        }

        query.get()
                .addOnSuccessListener(result -> {

                    lista.clear();
                    listaOriginal.clear();

                    for (var doc : result.getDocuments()) {
                        Avaliacao a = doc.toObject(Avaliacao.class);
                        if (a != null) {
                            a.id = doc.getId();
                            lista.add(a);
                            listaOriginal.add(a);
                        }
                    }

                    adapter.notifyDataSetChanged();
                })
                .addOnFailureListener(e ->
                        Toast.makeText(getContext(), "Erro ao carregar: " + e.getMessage(), Toast.LENGTH_SHORT).show()
                );
    }

    private void filtrarJogos(String texto) {

        lista.clear();

        for (Avaliacao a : listaOriginal) {
            if (a.jogoNome != null && a.jogoNome.toLowerCase().contains(texto.toLowerCase())) {
                lista.add(a);
            }
        }

        adapter.notifyDataSetChanged();
    }

    private void abrirPerfil(String userId) {

        Bundle bundle = new Bundle();
        bundle.putString("userId", userId);

        PerfilJogadorFragment frag = new PerfilJogadorFragment();
        frag.setArguments(bundle);

        requireActivity().getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.nav_host, frag)
                .addToBackStack(null)
                .commit();
    }
}
