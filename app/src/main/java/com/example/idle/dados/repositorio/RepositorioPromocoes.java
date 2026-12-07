package com.example.idle.dados.repositorio;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.lifecycle.MutableLiveData;

import com.example.idle.dados.modelo.Promocao;
import com.example.idle.dados.remoto.cheapshark.*;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.*;
import retrofit2.*;

public class RepositorioPromocoes {

    private static final long   TTL_MS     = 60 * 60 * 1000L; // 1 hora
    private static final String PREFS      = "cache_promocoes";
    private static final String KEY_PRINC  = "lista_principal";
    private static final String KEY_TODAS  = "lista_todas";
    private static final String KEY_TS     = "timestamp";

    private final SharedPreferences prefs;

    public RepositorioPromocoes(Context context) {
        this.prefs = context.getApplicationContext()
                            .getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    // ── Lista principal (sem duplicatas, menor preço) ──────────────────────
    public MutableLiveData<List<Promocao>> buscarPromocoes() {
        MutableLiveData<List<Promocao>> data = new MutableLiveData<>();
        ServicoCheapShark api = ClienteCheapShark.getClient().create(ServicoCheapShark.class);

        api.getPromocoes().enqueue(new Callback<List<Promocao>>() {
            @Override
            public void onResponse(Call<List<Promocao>> call, Response<List<Promocao>> resp) {
                if (resp.isSuccessful() && resp.body() != null) {
                    List<Promocao> dedup = deduplicar(resp.body());
                    salvarCache(KEY_PRINC, dedup);
                    data.setValue(dedup);
                } else {
                    data.setValue(lerCache(KEY_PRINC));
                }
            }
            @Override
            public void onFailure(Call<List<Promocao>> call, Throwable t) {
                data.setValue(lerCache(KEY_PRINC));
            }
        });
        return data;
    }

    // ── Todas as promoções (sem filtro) ───────────────────────────────────
    public MutableLiveData<List<Promocao>> buscarTodasPromocoes() {
        MutableLiveData<List<Promocao>> data = new MutableLiveData<>();
        ServicoCheapShark api = ClienteCheapShark.getClient().create(ServicoCheapShark.class);

        api.getPromocoes().enqueue(new Callback<List<Promocao>>() {
            @Override
            public void onResponse(Call<List<Promocao>> call, Response<List<Promocao>> resp) {
                if (resp.isSuccessful() && resp.body() != null) {
                    salvarCache(KEY_TODAS, resp.body());
                    data.setValue(resp.body());
                } else {
                    data.setValue(lerCache(KEY_TODAS));
                }
            }
            @Override
            public void onFailure(Call<List<Promocao>> call, Throwable t) {
                data.setValue(lerCache(KEY_TODAS));
            }
        });
        return data;
    }

    // ── Helpers ───────────────────────────────────────────────────────────

    private List<Promocao> deduplicar(List<Promocao> original) {
        Map<String, Promocao> mapa = new HashMap<>();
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

    private void salvarCache(String key, List<Promocao> lista) {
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
            prefs.edit()
                 .putString(key,    arr.toString())
                 .putLong(KEY_TS,   System.currentTimeMillis())
                 .apply();
        } catch (Exception ignored) {}
    }

    private List<Promocao> lerCache(String key) {
        long ts = prefs.getLong(KEY_TS, 0);
        if ((System.currentTimeMillis() - ts) >= TTL_MS) return null;
        String json = prefs.getString(key, null);
        if (json == null) return null;
        try {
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
}
