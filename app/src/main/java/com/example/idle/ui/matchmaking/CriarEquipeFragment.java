package com.example.idle.ui.matchmaking;

import com.example.idle.BuildConfig;
import android.os.Bundle;
import android.view.*;
import android.widget.*;

import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.idle.R;
import com.example.idle.dados.modelo.JogoIGDB;
import com.example.idle.dados.remoto.igdb.IGDBApi;
import com.example.idle.dados.remoto.igdb.RetrofitIGDB;
import com.example.idle.dados.remoto.igdb.TokenManager;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.*;

import okhttp3.MediaType;
import okhttp3.RequestBody;
import retrofit2.*;

public class CriarEquipeFragment extends Fragment {

    private EditText editNomeEquipe;
    private EditText editBuscarJogo;
    private EditText editQuantidade;
    private Spinner  spinnerModo;
    private Button   btnBuscarJogo;
    private Button   btnCriarEquipe;
    private RecyclerView recyclerJogos;

    private List<JogoIGDB> listaJogos = new ArrayList<>();
    private AdaptadorJogosEquipe adapter;
    private JogoIGDB jogoSelecionado;

    // 🔥 IGDB — API keys mantidas
    private final String CLIENT_ID     = BuildConfig.IGDB_CLIENT_ID;
    private final String CLIENT_SECRET = BuildConfig.IGDB_CLIENT_SECRET;

    private static final int MIN_JOGADORES = 2;
    private static final int MAX_JOGADORES = 20;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {

        View view = inflater.inflate(R.layout.fragment_criar_equipe, container, false);

        editNomeEquipe = view.findViewById(R.id.editNomeEquipe);
        editBuscarJogo = view.findViewById(R.id.editBuscarJogo);
        editQuantidade = view.findViewById(R.id.editQuantidade);
        spinnerModo    = view.findViewById(R.id.spinnerModo);
        btnBuscarJogo  = view.findViewById(R.id.btnBuscarJogo);
        btnCriarEquipe = view.findViewById(R.id.btnCriarEquipe);
        recyclerJogos  = view.findViewById(R.id.recyclerJogosEquipe);

        recyclerJogos.setLayoutManager(new LinearLayoutManager(getContext()));

        adapter = new AdaptadorJogosEquipe(listaJogos, jogo -> {
            jogoSelecionado = jogo;
            editBuscarJogo.setError(null);
            Toast.makeText(getContext(), "Jogo selecionado: " + jogo.name, Toast.LENGTH_SHORT).show();
        });

        recyclerJogos.setAdapter(adapter);

        ArrayAdapter<String> modos = new ArrayAdapter<>(
                requireContext(),
                android.R.layout.simple_spinner_dropdown_item,
                new String[]{"Casual", "Competitivo"}
        );
        spinnerModo.setAdapter(modos);

        TokenManager.gerarToken(CLIENT_ID, CLIENT_SECRET);

        btnBuscarJogo.setOnClickListener(v -> buscarJogo());
        btnCriarEquipe.setOnClickListener(v -> criarEquipe());

        return view;
    }

    private void buscarJogo() {

        editBuscarJogo.setError(null);
        String busca = editBuscarJogo.getText().toString().trim();

        if (busca.isEmpty()) {
            editBuscarJogo.setError("Digite o nome do jogo para buscar");
            editBuscarJogo.requestFocus();
            return;
        }

        if (busca.length() < 2) {
            editBuscarJogo.setError("Nome muito curto para buscar");
            editBuscarJogo.requestFocus();
            return;
        }

        btnBuscarJogo.setEnabled(false);
        btnBuscarJogo.setText("Buscando...");

        IGDBApi api = RetrofitIGDB.getClient().create(IGDBApi.class);

        String query = "search \"" + busca + "\"; fields name, cover.url, external_games.uid, external_games.category, rating; limit 5;";

        RequestBody body = RequestBody.create(MediaType.parse("text/plain"), query);
        String token = "Bearer " + TokenManager.token;

        api.listarJogos(CLIENT_ID, token, body)
                .enqueue(new Callback<List<JogoIGDB>>() {

                    @Override
                    public void onResponse(Call<List<JogoIGDB>> call, Response<List<JogoIGDB>> response) {

                        btnBuscarJogo.setEnabled(true);
                        btnBuscarJogo.setText("Buscar jogo");

                        if (response.isSuccessful() && response.body() != null && !response.body().isEmpty()) {
                            listaJogos.clear();
                            listaJogos.addAll(response.body());
                            adapter.notifyDataSetChanged();
                        } else {
                            Toast.makeText(getContext(), "Nenhum jogo encontrado com esse nome", Toast.LENGTH_SHORT).show();
                        }
                    }

                    @Override
                    public void onFailure(Call<List<JogoIGDB>> call, Throwable t) {
                        btnBuscarJogo.setEnabled(true);
                        btnBuscarJogo.setText("Buscar jogo");
                        Toast.makeText(getContext(), "Erro de conexão. Verifique sua internet", Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void criarEquipe() {

        editNomeEquipe.setError(null);
        editBuscarJogo.setError(null);
        editQuantidade.setError(null);

        String nomeEquipe      = editNomeEquipe.getText().toString().trim();
        String quantidadeTexto = editQuantidade.getText().toString().trim();

        boolean valido = true;

        if (nomeEquipe.isEmpty()) {
            editNomeEquipe.setError("Informe o nome da equipe");
            editNomeEquipe.requestFocus();
            valido = false;
        } else if (nomeEquipe.length() < 2) {
            editNomeEquipe.setError("Nome muito curto (mínimo 2 caracteres)");
            editNomeEquipe.requestFocus();
            valido = false;
        } else if (nomeEquipe.length() > 30) {
            editNomeEquipe.setError("Nome muito longo (máximo 30 caracteres)");
            editNomeEquipe.requestFocus();
            valido = false;
        }

        if (jogoSelecionado == null) {
            editBuscarJogo.setError("Busque e selecione um jogo da lista");
            if (valido) editBuscarJogo.requestFocus();
            valido = false;
        }

        if (quantidadeTexto.isEmpty()) {
            editQuantidade.setError("Informe o número de jogadores");
            if (valido) editQuantidade.requestFocus();
            valido = false;
        } else {
            int quantidade;
            try {
                quantidade = Integer.parseInt(quantidadeTexto);
            } catch (NumberFormatException e) {
                editQuantidade.setError("Número inválido");
                if (valido) editQuantidade.requestFocus();
                valido = false;
                quantidade = 0;
            }

            if (valido) {
                if (quantidade < MIN_JOGADORES) {
                    editQuantidade.setError("Mínimo de " + MIN_JOGADORES + " jogadores");
                    editQuantidade.requestFocus();
                    valido = false;
                } else if (quantidade > MAX_JOGADORES) {
                    editQuantidade.setError("Máximo de " + MAX_JOGADORES + " jogadores");
                    editQuantidade.requestFocus();
                    valido = false;
                }
            }
        }

        if (!valido) return;

        int quantidade = Integer.parseInt(quantidadeTexto);
        String uid = FirebaseAuth.getInstance().getUid();

        // Um usuário pode participar de várias equipes
        salvarEquipe(nomeEquipe, quantidade, uid);
    }

    private void salvarEquipe(String nomeEquipe, int quantidade, String uid) {

        btnCriarEquipe.setEnabled(false);

        List<String> membros = new ArrayList<>();
        membros.add(uid);

        Map<String, Object> equipe = new HashMap<>();
        equipe.put("nomeEquipe", nomeEquipe);
        equipe.put("jogoNome", jogoSelecionado.name);
        equipe.put("modo", spinnerModo.getSelectedItem().toString());
        equipe.put("maxJogadores", quantidade);
        equipe.put("liderId", uid);
        equipe.put("membros", membros);
        equipe.put("fechada", false);

        if (jogoSelecionado.cover != null) {
            equipe.put("jogoCapa", jogoSelecionado.getCapaUrl() != null ? jogoSelecionado.getCapaUrl() : "");
        }

        FirebaseFirestore.getInstance()
                .collection("equipes")
                .add(equipe)
                .addOnSuccessListener(doc -> {

                    com.example.idle.utils.EquipeHelper.entrar(doc.getId(), uid, null);

                    Toast.makeText(getContext(), "Equipe \"" + nomeEquipe + "\" criada!", Toast.LENGTH_SHORT).show();
                    requireActivity().getSupportFragmentManager().popBackStack();
                })
                .addOnFailureListener(e -> {
                    btnCriarEquipe.setEnabled(true);
                    Toast.makeText(getContext(), "Erro ao criar equipe. Tente novamente", Toast.LENGTH_SHORT).show();
                });
    }
}
