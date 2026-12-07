package com.example.idle.dados.repositorio;

import com.example.idle.BuildConfig;
import android.content.Context;
import android.content.SharedPreferences;

import androidx.lifecycle.MutableLiveData;

import com.example.idle.dados.modelo.Noticia;
import com.example.idle.dados.remoto.news.*;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.*;
import retrofit2.*;

public class RepositorioNoticias {

    private static final String API_KEY   = BuildConfig.NEWS_API_KEY;
    private static final long   TTL_MS    = 6 * 60 * 60 * 1000L; // 6 horas
    private static final String PREFS     = "cache_noticias";
    private static final String KEY_DATA  = "artigos";
    private static final String KEY_TS    = "timestamp";

    private final SharedPreferences prefs;

    public RepositorioNoticias(Context context) {
        this.prefs = context.getApplicationContext()
                            .getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public MutableLiveData<List<Noticia>> buscarNoticias() {
        MutableLiveData<List<Noticia>> data = new MutableLiveData<>();
        ServicoNoticias api = ClienteNoticias.getClient().create(ServicoNoticias.class);

        api.buscarNoticias("jogos OR games", "pt", API_KEY)
                .enqueue(new Callback<RespostaNoticias>() {
                    @Override
                    public void onResponse(Call<RespostaNoticias> call,
                                           Response<RespostaNoticias> resp) {
                        if (resp.isSuccessful() && resp.body() != null
                                && resp.body().articles != null
                                && !resp.body().articles.isEmpty()) {
                            salvarCache(resp.body().articles);
                            data.setValue(resp.body().articles);
                        } else {
                            data.setValue(lerCache());
                        }
                    }
                    @Override
                    public void onFailure(Call<RespostaNoticias> call, Throwable t) {
                        data.setValue(lerCache());
                    }
                });
        return data;
    }

    private void salvarCache(List<Noticia> artigos) {
        try {
            JSONArray arr = new JSONArray();
            for (Noticia n : artigos) {
                JSONObject o = new JSONObject();
                o.put("title",       n.title       != null ? n.title       : "");
                o.put("description", n.description != null ? n.description : "");
                o.put("url",         n.url         != null ? n.url         : "");
                o.put("urlToImage",  n.urlToImage  != null ? n.urlToImage  : "");
                arr.put(o);
            }
            prefs.edit()
                 .putString(KEY_DATA, arr.toString())
                 .putLong(KEY_TS,     System.currentTimeMillis())
                 .apply();
        } catch (Exception ignored) {}
    }

    private List<Noticia> lerCache() {
        long ts = prefs.getLong(KEY_TS, 0);
        if ((System.currentTimeMillis() - ts) >= TTL_MS) return null;
        String json = prefs.getString(KEY_DATA, null);
        if (json == null) return null;
        try {
            JSONArray arr = new JSONArray(json);
            List<Noticia> lista = new ArrayList<>();
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                Noticia n     = new Noticia();
                n.title       = o.optString("title");
                n.description = o.optString("description");
                n.url         = o.optString("url");
                n.urlToImage  = o.optString("urlToImage");
                lista.add(n);
            }
            return lista;
        } catch (Exception e) { return null; }
    }
}
