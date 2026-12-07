package com.example.idle.dados.remoto.cambio;

import com.example.idle.dados.modelo.RespostaCambio;

import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.Path;

public interface ServicoCambio {

    @GET("v6/{key}/latest/USD")
    Call<RespostaCambio> getCambio(@Path("key") String apiKey);
}