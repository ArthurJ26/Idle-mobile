package com.example.idle.ui.promocoes;

import com.example.idle.BuildConfig;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.*;
import android.widget.*;

import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.idle.R;
import com.example.idle.dados.modelo.Promocao;
import com.example.idle.dados.remoto.cheapshark.ClienteCheapShark;
import com.example.idle.dados.remoto.cheapshark.ServicoCheapShark;
import com.example.idle.dados.remoto.cambio.ClienteCambio;
import com.example.idle.dados.remoto.cambio.ServicoCambio;
import com.example.idle.dados.modelo.RespostaCambio;
import com.example.idle.utils.ConversorMoeda;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.*;

import retrofit2.*;

public class PromocoesFragment extends Fragment {

    private RecyclerView recycler;
    private ProgressBar  progress;
    private TextView     textVazio;
    private EditText     editBusca;
    private Button       btnBuscar;

    // Lista completa (cache em memória para filtrar sem nova chamada à API)
    private final List<Promocao> listaCompleta = new ArrayList<>();

    private static final String PREFS    = "cache_promocoes";
    private static final String KEY_DATA = "lista_principal";
    private static final String KEY_TS   = "timestamp";
    private static final long   TTL_MS   = 60 * 60 * 1000L;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {

        View view = inflater.inflate(R.layout.fragment_promocoes, container, false);

        recycler  = view.findViewById(R.id.recyclerPromocoes);
        progress  = view.findViewById(R.id.progressPromocoes);
        textVazio = view.findViewById(R.id.textVazioPromocoes);
        editBusca = view.findViewById(R.id.editBuscaPromo);
        btnBuscar = view.findViewById(R.id.btnBuscarPromo);

        recycler.setLayoutManager(new LinearLayoutManager(getContext()));

        // Buscar ao clicar no botão
        btnBuscar.setOnClickListener(v -> filtrar());

        // Buscar ao pressionar "Search" no teclado
        editBusca.setOnEditorActionListener((tv, actionId, event) -> {
            filtrar();
            return true;
        });

        buscarCambioEPromocoes();
        return view;
    }

    /** Filtra a lista em memória pelo texto digitado */
    private void filtrar() {
        String query = editBusca.getText().toString().trim().toLowerCase(Locale.ROOT);

        if (query.isEmpty()) {
            mostrar(listaCompleta);
            return;
        }

        List<Promocao> filtrada = new ArrayList<>();
        for (Promocao p : listaCompleta) {
            if (p.title != null && p.title.toLowerCase(Locale.ROOT).contains(query))
                filtrada.add(p);
        }

        if (filtrada.isEmpty()) {
            mostrarVazio("Nenhuma promoção encontrada para \"" + editBusca.getText().toString().trim() + "\".");
        } else {
            mostrar(filtrada);
        }
    }

    private void buscarCambioEPromocoes() {
        if (progress != null) progress.setVisibility(View.VISIBLE);

        // Câmbio (independente)
        ClienteCambio.getClient().create(ServicoCambio.class)
                .getCambio(BuildConfig.EXCHANGE_RATE_API_KEY)
                .enqueue(new Callback<RespostaCambio>() {
                    @Override
                    public void onResponse(Call<RespostaCambio> call, Response<RespostaCambio> resp) {
                        if (resp.isSuccessful() && resp.body() != null
                                && resp.body().conversion_rates != null) {
                            Double brl = resp.body().conversion_rates.get("BRL");
                            if (brl != null) ConversorMoeda.setTaxa(brl);
                        }
                    }
                    @Override public void onFailure(Call<RespostaCambio> c, Throwable t) {}
                });

        // Promoções — tenta cache local primeiro
        List<Promocao> cache = lerCacheLocal();
        if (cache != null && !cache.isEmpty()) {
            listaCompleta.clear();
            listaCompleta.addAll(cache);
            mostrar(listaCompleta);
            buscarApi(true);
            return;
        }
        buscarApi(false);
    }

    private void buscarApi(boolean temCache) {
        ClienteCheapShark.getClient().create(ServicoCheapShark.class)
                .getPromocoes()
                .enqueue(new Callback<List<Promocao>>() {
                    @Override
                    public void onResponse(Call<List<Promocao>> call, Response<List<Promocao>> resp) {
                        if (!isAdded()) return;
                        if (resp.isSuccessful() && resp.body() != null && !resp.body().isEmpty()) {
                            List<Promocao> dedup = deduplicar(resp.body());
                            salvarCacheLocal(dedup);
                            listaCompleta.clear();
                            listaCompleta.addAll(dedup);
                            mostrar(dedup);
                        } else if (!temCache) {
                            mostrarVazio("Nenhuma promoção encontrada.");
                        }
                    }
                    @Override
                    public void onFailure(Call<List<Promocao>> call, Throwable t) {
                        if (!isAdded()) return;
                        if (!temCache) mostrarVazio("Sem conexão. Tente novamente.");
                    }
                });
    }

    private void mostrar(List<Promocao> lista) {
        if (!isAdded()) return;
        if (progress  != null) progress.setVisibility(View.GONE);
        if (textVazio != null) textVazio.setVisibility(View.GONE);
        recycler.setAdapter(new AdaptadorPromocoes(lista));
    }

    private void mostrarVazio(String msg) {
        if (!isAdded()) return;
        if (progress  != null) progress.setVisibility(View.GONE);
        recycler.setAdapter(null);
        if (textVazio != null) {
            textVazio.setText(msg);
            textVazio.setVisibility(View.VISIBLE);
        }
    }

    // ── Cache local ───────────────────────────────────────────────────────

    private void salvarCacheLocal(List<Promocao> lista) {
        try {
            JSONArray arr = new JSONArray();
            for (Promocao p : lista) {
                JSONObject o = new JSONObject();
                o.put("title",       p.title       != null ? p.title       : "");
                o.put("salePrice",   p.salePrice   != null ? p.salePrice   : "0");
                o.put("normalPrice", p.normalPrice != null ? p.normalPrice : "0");
                o.put("thumb",       p.thumb       != null ? p.thumb       : "");
                o.put("storeID",     p.storeID     != null ? p.storeID     : "");
                arr.put(o);
            }
            requireContext().getSharedPreferences(PREFS, 0).edit()
                    .putString(KEY_DATA, arr.toString())
                    .putLong(KEY_TS,     System.currentTimeMillis())
                    .apply();
        } catch (Exception ignored) {}
    }

    private List<Promocao> lerCacheLocal() {
        try {
            SharedPreferences sp = requireContext().getSharedPreferences(PREFS, 0);
            long ts = sp.getLong(KEY_TS, 0);
            if ((System.currentTimeMillis() - ts) >= TTL_MS) return null;
            String json = sp.getString(KEY_DATA, null);
            if (json == null) return null;
            JSONArray arr = new JSONArray(json);
            List<Promocao> lista = new ArrayList<>();
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                Promocao p    = new Promocao();
                p.title       = o.optString("title");
                p.salePrice   = o.optString("salePrice");
                p.normalPrice = o.optString("normalPrice");
                p.thumb       = o.optString("thumb");
                p.storeID     = o.optString("storeID");
                lista.add(p);
            }
            return lista;
        } catch (Exception e) { return null; }
    }

    private List<Promocao> deduplicar(List<Promocao> original) {
        Map<String, Promocao> mapa = new LinkedHashMap<>();
        for (Promocao p : original) {
            if (p.title == null) continue;
            if (!mapa.containsKey(p.title)) {
                mapa.put(p.title, p);
            } else {
                try {
                    double novo  = Double.parseDouble(p.salePrice);
                    double atual = Double.parseDouble(mapa.get(p.title).salePrice);
                    if (novo < atual) mapa.put(p.title, p);
                } catch (Exception ignored) {}
            }
        }
        return new ArrayList<>(mapa.values());
    }
}
