package com.example.idle.dados.repositorio;

import com.example.idle.BuildConfig;
import android.content.Context;
import android.content.SharedPreferences;

import androidx.lifecycle.MutableLiveData;

import com.example.idle.dados.modelo.RespostaCambio;
import com.example.idle.dados.remoto.cambio.*;

import retrofit2.*;

public class RepositorioCambio {

    private static final String API_KEY  = BuildConfig.EXCHANGE_RATE_API_KEY;
    private static final String PREFS    = "cache_cambio";
    private static final String KEY_BRL  = "taxa_brl";
    private static final String KEY_TIME = "timestamp";
    private static final long   TTL_MS   = 24 * 60 * 60 * 1000L; // 24 horas
    private static final double FALLBACK = 5.0;

    private final SharedPreferences prefs;

    public RepositorioCambio(Context context) {
        this.prefs = context.getApplicationContext()
                            .getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public MutableLiveData<Double> getDolarParaReal() {
        MutableLiveData<Double> data = new MutableLiveData<>();

        ServicoCambio api = ClienteCambio.getClient().create(ServicoCambio.class);

        api.getCambio(API_KEY).enqueue(new Callback<RespostaCambio>() {
            @Override
            public void onResponse(Call<RespostaCambio> call,
                                   Response<RespostaCambio> response) {
                if (response.isSuccessful() && response.body() != null
                        && response.body().conversion_rates != null) {
                    Double brl = response.body().conversion_rates.get("BRL");
                    if (brl != null) {
                        // ✅ Salva no cache
                        prefs.edit()
                             .putFloat(KEY_BRL, brl.floatValue())
                             .putLong(KEY_TIME, System.currentTimeMillis())
                             .apply();
                        data.setValue(brl);
                        return;
                    }
                }
                // Falha na resposta → tenta cache
                data.setValue(lerCache());
            }

            @Override
            public void onFailure(Call<RespostaCambio> call, Throwable t) {
                // Sem conexão → tenta cache
                data.setValue(lerCache());
            }
        });

        return data;
    }

    /** Lê o cache se ainda for válido (< 24h); usa R$ 5,00 se não houver */
    private double lerCache() {
        long salvoEm = prefs.getLong(KEY_TIME, 0);
        boolean valido = (System.currentTimeMillis() - salvoEm) < TTL_MS;
        if (valido && prefs.contains(KEY_BRL)) {
            return prefs.getFloat(KEY_BRL, (float) FALLBACK);
        }
        return FALLBACK;
    }
}
