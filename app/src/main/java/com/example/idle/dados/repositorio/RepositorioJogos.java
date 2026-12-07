package com.example.idle.dados.repositorio;

import com.example.idle.BuildConfig;
import android.content.Context;
import android.content.SharedPreferences;

import androidx.lifecycle.MutableLiveData;

import com.example.idle.dados.modelo.JogoIGDB;
import com.example.idle.dados.remoto.igdb.IGDBApi;
import com.example.idle.dados.remoto.igdb.RetrofitIGDB;
import com.example.idle.dados.remoto.igdb.TokenManager;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.*;

import okhttp3.MediaType;
import okhttp3.RequestBody;
import retrofit2.*;

public class RepositorioJogos {

    private static final String CLIENT_ID     = BuildConfig.IGDB_CLIENT_ID;
    private static final String CLIENT_SECRET = BuildConfig.IGDB_CLIENT_SECRET;

    // Cache LOCAL — não usa Firebase, não cresce no servidor
    private static final long   TTL_MS     = 7L * 24 * 60 * 60 * 1000; // 7 dias
    private static final String PREFS_NAME = "cache_jogos";
    private static final int    MAX_TERMOS = 50; // limite de termos armazenados

    private final SharedPreferences prefs;

    public RepositorioJogos() {
        // Sem cache local — usado pelo ViewModelJogos
        this.prefs = null;
    }

    public RepositorioJogos(Context context) {
        this.prefs = context.getApplicationContext()
                            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    public MutableLiveData<List<JogoIGDB>> buscarJogos(String busca) {
        MutableLiveData<List<JogoIGDB>> data = new MutableLiveData<>();

        String cacheKey = busca.trim().toLowerCase(Locale.ROOT);

        // Verifica cache local primeiro
        List<JogoIGDB> cached = prefs != null ? lerCache(cacheKey) : null;
        if (cached != null) {
            data.setValue(cached); // hit — sem chamada de rede
            return data;
        }

        // Cache miss — chama IGDB
        chamarIGDB(busca, cacheKey, data);
        return data;
    }

    // ── IGDB ──────────────────────────────────────────────────────────────
    private void chamarIGDB(String busca, String cacheKey,
                             MutableLiveData<List<JogoIGDB>> data) {

        TokenManager.gerarToken(CLIENT_ID, CLIENT_SECRET);

        new android.os.Handler().postDelayed(() -> {

            IGDBApi api   = RetrofitIGDB.getClient().create(IGDBApi.class);
            String  query = "search \"" + busca + "\"; fields name, cover.url, external_games.uid, external_games.category; limit 20;";
            RequestBody body  = RequestBody.create(MediaType.parse("text/plain"), query);
            String  token = "Bearer " + TokenManager.token;

            api.listarJogos(CLIENT_ID, token, body)
                    .enqueue(new Callback<List<JogoIGDB>>() {
                        @Override
                        public void onResponse(Call<List<JogoIGDB>> call,
                                               Response<List<JogoIGDB>> resp) {
                            if (resp.isSuccessful() && resp.body() != null
                                    && !resp.body().isEmpty()) {
                                if (prefs != null) salvarCache(cacheKey, resp.body());
                                data.setValue(resp.body());
                            } else {
                                // Resposta ruim → usa cache mesmo expirado
                                data.setValue(prefs != null ? lerCacheForçado(cacheKey) : null);
                            }
                        }

                        @Override
                        public void onFailure(Call<List<JogoIGDB>> call, Throwable t) {
                            data.setValue(prefs != null ? lerCacheForçado(cacheKey) : null);
                        }
                    });

        }, 2000);
    }

    // ── Cache (SharedPreferences + JSON) ──────────────────────────────────

    /** Retorna lista se cache existe E ainda é válido; null caso contrário */
    private List<JogoIGDB> lerCache(String cacheKey) {
        String json = prefs.getString("data_" + cacheKey, null);
        long   ts   = prefs.getLong("ts_"   + cacheKey, 0);
        if (json == null) return null;
        if ((System.currentTimeMillis() - ts) >= TTL_MS) return null;
        return parseJson(json);
    }

    /** Lê o cache mesmo expirado (fallback offline) */
    private List<JogoIGDB> lerCacheForçado(String cacheKey) {
        String json = prefs.getString("data_" + cacheKey, null);
        return json != null ? parseJson(json) : null;
    }

    private void salvarCache(String cacheKey, List<JogoIGDB> jogos) {
        // Limpa termos antigos se atingir o limite
        if (prefs.getAll().size() / 2 >= MAX_TERMOS) limparCacheAntigo();

        try {
            JSONArray arr = new JSONArray();
            for (JogoIGDB j : jogos) {
                JSONObject o = new JSONObject();
                o.put("id",   j.id);
                o.put("name", j.name != null ? j.name : "");
                o.put("coverUrl", j.cover != null && j.cover.url != null
                        ? j.cover.url : "");
                // Salva Steam appid para restaurar a capa correta
                String sid = j.getSteamAppId();
                o.put("steamAppId", sid != null ? sid : "");
                arr.put(o);
            }
            prefs.edit()
                 .putString("data_" + cacheKey, arr.toString())
                 .putLong("ts_"    + cacheKey, System.currentTimeMillis())
                 .apply();
        } catch (Exception ignored) {}
    }

    private List<JogoIGDB> parseJson(String json) {
        try {
            JSONArray arr = new JSONArray(json);
            List<JogoIGDB> lista = new ArrayList<>();
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                JogoIGDB j   = new JogoIGDB();
                j.id   = o.optInt("id");
                j.name = o.optString("name");
                String url = o.optString("coverUrl");
                // Restaura Steam appid → getCapaUrl() retorna capa Steam
                String steamAppId = o.optString("steamAppId");
                if (!steamAppId.isEmpty()) {
                    JogoIGDB.ExternalGame eg = new JogoIGDB.ExternalGame();
                    eg.category = 1;
                    eg.uid = steamAppId;
                    j.external_games = java.util.Collections.singletonList(eg);
                }
                if (!url.isEmpty()) {
                    JogoIGDB.Cover c = new JogoIGDB.Cover();
                    c.url = url;
                    j.cover = c;
                }
                lista.add(j);
            }
            return lista;
        } catch (Exception e) { return null; }
    }

    /** Remove os 10 termos acessados há mais tempo */
    private void limparCacheAntigo() {
        Map<String, Long> timestamps = new HashMap<>();
        for (Map.Entry<String, ?> e : prefs.getAll().entrySet()) {
            if (e.getKey().startsWith("ts_") && e.getValue() instanceof Long)
                timestamps.put(e.getKey().substring(3), (Long) e.getValue());
        }
        timestamps.entrySet().stream()
                .sorted(Map.Entry.comparingByValue())
                .limit(10)
                .forEach(e -> prefs.edit()
                        .remove("data_" + e.getKey())
                        .remove("ts_"   + e.getKey())
                        .apply());
    }
    public MutableLiveData<java.util.List<com.example.idle.dados.remoto.steam.RespostaSteam.JogoSteam>> getJogosSteam() {
        MutableLiveData<java.util.List<com.example.idle.dados.remoto.steam.RespostaSteam.JogoSteam>> data = new MutableLiveData<>();
        com.example.idle.dados.remoto.steam.ServicoSteam api =
                com.example.idle.dados.remoto.steam.ClienteSteam.getClient()
                        .create(com.example.idle.dados.remoto.steam.ServicoSteam.class);
        api.getJogosUsuario("SEU_STEAM_KEY", "SEU_STEAM_ID", true)
                .enqueue(new retrofit2.Callback<com.example.idle.dados.remoto.steam.RespostaSteam>() {
                    @Override public void onResponse(retrofit2.Call<com.example.idle.dados.remoto.steam.RespostaSteam> call, retrofit2.Response<com.example.idle.dados.remoto.steam.RespostaSteam> r) {
                        data.setValue(r.isSuccessful() && r.body() != null && r.body().response != null ? r.body().response.games : null);
                    }
                    @Override public void onFailure(retrofit2.Call<com.example.idle.dados.remoto.steam.RespostaSteam> call, Throwable t) { data.setValue(null); }
                });
        return data;
    }

}
