package com.example.idle.ui.jogos;

import com.example.idle.BuildConfig;
import android.os.Bundle;
import android.os.Handler;
import android.text.TextUtils;
import android.view.*;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.Toast;

import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.idle.R;
import com.example.idle.dados.modelo.JogoIGDB;
import com.example.idle.dados.remoto.igdb.IGDBApi;
import com.example.idle.dados.remoto.igdb.RetrofitIGDB;
import com.example.idle.dados.remoto.igdb.TokenManager;

import java.util.ArrayList;
import java.util.List;

import okhttp3.MediaType;
import okhttp3.RequestBody;
import retrofit2.*;

public class ListaJogosFragment extends Fragment {

    private RecyclerView recycler;
    private AdaptadorJogos adapter;
    private List<JogoIGDB> lista = new ArrayList<>();

    private EditText editBusca;
    private Button btnBuscar;

    private final String CLIENT_ID = BuildConfig.IGDB_CLIENT_ID;
    private final String CLIENT_SECRET = BuildConfig.IGDB_CLIENT_SECRET;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {

        View view = inflater.inflate(R.layout.fragment_lista_jogos, container, false);

        recycler = view.findViewById(R.id.recyclerJogos);
        editBusca = view.findViewById(R.id.editBusca);
        btnBuscar = view.findViewById(R.id.btnBuscar);

        recycler.setLayoutManager(new LinearLayoutManager(getContext()));

        adapter = new AdaptadorJogos(lista);
        recycler.setAdapter(adapter);

        // 🔥 GERA TOKEN
        TokenManager.gerarToken(CLIENT_ID, CLIENT_SECRET);

        // 🔥 ESPERA TOKEN E CARREGA POPULARES
        new Handler().postDelayed(this::carregarJogos, 2000);

        // 🔍 BOTÃO BUSCAR
        btnBuscar.setOnClickListener(v -> {

            String texto = editBusca.getText().toString().trim();

            if (TextUtils.isEmpty(texto)) {
                carregarJogos(); // volta para populares
            } else {
                buscarJogo(texto);
            }
        });

        return view;
    }

    // 🔍 BUSCA POR NOME
    private void buscarJogo(String nome) {

        IGDBApi api = RetrofitIGDB.getClient().create(IGDBApi.class);

        String query = "search \"" + nome + "\"; " +
                "fields name, cover.url, external_games.uid, external_games.category; limit 20;";

        RequestBody body = RequestBody.create(
                MediaType.parse("text/plain"),
                query
        );

        String token = "Bearer " + TokenManager.token;

        api.listarJogos(CLIENT_ID, token, body)
                .enqueue(new Callback<List<JogoIGDB>>() {
                    @Override
                    public void onResponse(Call<List<JogoIGDB>> call, Response<List<JogoIGDB>> response) {

                        if (response.isSuccessful() && response.body() != null) {

                            lista.clear();
                            lista.addAll(response.body());
                            adapter.notifyDataSetChanged();

                        } else {
                            Toast.makeText(getContext(), "Nenhum resultado", Toast.LENGTH_SHORT).show();
                        }
                    }

                    @Override
                    public void onFailure(Call<List<JogoIGDB>> call, Throwable t) {
                        Toast.makeText(getContext(), "Erro na busca", Toast.LENGTH_SHORT).show();
                        t.printStackTrace();
                    }
                });
    }

    // 🔥 JOGOS POPULARES
    private void carregarJogos() {

        IGDBApi api = RetrofitIGDB.getClient().create(IGDBApi.class);

        RequestBody body = RequestBody.create(
                MediaType.parse("text/plain"),
                "fields name, cover.url, external_games.uid, external_games.category, total_rating_count, rating; " +
                        "where total_rating_count > 100; " +
                        "sort total_rating_count desc; " +
                        "limit 20;"
        );

        String token = "Bearer " + TokenManager.token;

        api.listarJogos(CLIENT_ID, token, body)
                .enqueue(new Callback<List<JogoIGDB>>() {
                    @Override
                    public void onResponse(Call<List<JogoIGDB>> call, Response<List<JogoIGDB>> response) {

                        if (response.isSuccessful() && response.body() != null) {

                            lista.clear();
                            lista.addAll(response.body());
                            adapter.notifyDataSetChanged();

                        } else {
                            Toast.makeText(getContext(), "Erro ao carregar jogos", Toast.LENGTH_SHORT).show();
                        }
                    }

                    @Override
                    public void onFailure(Call<List<JogoIGDB>> call, Throwable t) {
                        Toast.makeText(getContext(), "Erro de conexão", Toast.LENGTH_SHORT).show();
                        t.printStackTrace();
                    }
                });
    }
}