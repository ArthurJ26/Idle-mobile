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

public class ProcurarTimeFragment extends Fragment {

    private EditText      editBuscarJogo;
    private Button        btnBuscarJogo, btnIniciarBusca;
    private TextView      textJogoSelecionado;
    private RecyclerView  recyclerJogos;
    private RadioGroup    radioGroupModo;

    private List<JogoIGDB>       listaJogos = new ArrayList<>();
    private AdaptadorJogosEquipe adapterJogos;
    private JogoIGDB             jogoSelecionado;

    private final String CLIENT_ID     = BuildConfig.IGDB_CLIENT_ID;
    private final String CLIENT_SECRET = BuildConfig.IGDB_CLIENT_SECRET;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {

        View view = inflater.inflate(R.layout.fragment_procurar_time, container, false);

        editBuscarJogo      = view.findViewById(R.id.editBuscarJogo);
        btnBuscarJogo       = view.findViewById(R.id.btnBuscarJogo);
        btnIniciarBusca     = view.findViewById(R.id.btnIniciarBusca);
        textJogoSelecionado = view.findViewById(R.id.textJogoSelecionado);
        recyclerJogos       = view.findViewById(R.id.recyclerJogos);
        radioGroupModo      = view.findViewById(R.id.radioGroupModo);

        recyclerJogos.setLayoutManager(new LinearLayoutManager(getContext()));

        adapterJogos = new AdaptadorJogosEquipe(listaJogos, jogo -> {
            jogoSelecionado = jogo;
            editBuscarJogo.setError(null);
            textJogoSelecionado.setText("Jogo selecionado: " + jogo.name);
            textJogoSelecionado.setVisibility(View.VISIBLE);
            listaJogos.clear();
            adapterJogos.notifyDataSetChanged();
        });
        recyclerJogos.setAdapter(adapterJogos);

        TokenManager.gerarToken(CLIENT_ID, CLIENT_SECRET);

        btnBuscarJogo.setOnClickListener(v   -> buscarJogo());
        btnIniciarBusca.setOnClickListener(v -> iniciarBusca());

        return view;
    }

    private void buscarJogo() {
        editBuscarJogo.setError(null);
        String busca = editBuscarJogo.getText().toString().trim();

        if (busca.length() < 2) {
            editBuscarJogo.setError("Digite ao menos 2 caracteres");
            editBuscarJogo.requestFocus();
            return;
        }

        btnBuscarJogo.setEnabled(false);
        btnBuscarJogo.setText("Buscando...");

        IGDBApi api = RetrofitIGDB.getClient().create(IGDBApi.class);
        String  query = "search \"" + busca + "\"; fields name, cover.url, external_games.uid, external_games.category, rating; limit 5;";
        RequestBody body  = RequestBody.create(MediaType.parse("text/plain"), query);
        String      token = "Bearer " + TokenManager.token;

        api.listarJogos(CLIENT_ID, token, body)
                .enqueue(new Callback<List<JogoIGDB>>() {
                    @Override
                    public void onResponse(Call<List<JogoIGDB>> call,
                                           Response<List<JogoIGDB>> response) {
                        btnBuscarJogo.setEnabled(true);
                        btnBuscarJogo.setText("Buscar");
                        if (response.isSuccessful() && response.body() != null
                                && !response.body().isEmpty()) {
                            listaJogos.clear();
                            listaJogos.addAll(response.body());
                            adapterJogos.notifyDataSetChanged();
                        } else {
                            Toast.makeText(getContext(),
                                    "Nenhum jogo encontrado", Toast.LENGTH_SHORT).show();
                        }
                    }

                    @Override
                    public void onFailure(Call<List<JogoIGDB>> call, Throwable t) {
                        btnBuscarJogo.setEnabled(true);
                        btnBuscarJogo.setText("Buscar");
                        Toast.makeText(getContext(),
                                "Erro de conexão. Verifique sua internet",
                                Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void iniciarBusca() {
        if (jogoSelecionado == null) {
            editBuscarJogo.setError("Busque e selecione um jogo");
            editBuscarJogo.requestFocus();
            return;
        }

        int radioId = radioGroupModo.getCheckedRadioButtonId();
        String modo = (radioId == R.id.radioCompetitivo) ? "Competitivo" : "Casual";

        String uid = FirebaseAuth.getInstance().getUid();
        btnIniciarBusca.setEnabled(false);
        btnIniciarBusca.setText("Aguarde...");

        FirebaseFirestore.getInstance()
                .collection("usuarios").document(uid)
                .update(
                        "procurandoEquipe",     true,
                        "jogoQueEstouBuscando", jogoSelecionado.name,
                        "modoProcurando",       modo
                )
                .addOnSuccessListener(u -> {
                    Toast.makeText(getContext(),
                            "Procurando time de " + jogoSelecionado.name + " (" + modo + ")",
                            Toast.LENGTH_SHORT).show();
                    requireActivity().getSupportFragmentManager().popBackStack();
                })
                .addOnFailureListener(e -> {
                    btnIniciarBusca.setEnabled(true);
                    btnIniciarBusca.setText("Iniciar busca");
                    Toast.makeText(getContext(), "Erro. Tente novamente.", Toast.LENGTH_SHORT).show();
                });
    }
}
