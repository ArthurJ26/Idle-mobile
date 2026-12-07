package com.example.idle.dados.remoto.cheapshark;

import okhttp3.OkHttpClient;
import okhttp3.Request;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

public class ClienteCheapShark {

    private static final String BASE_URL   = "https://www.cheapshark.com/api/1.0/";
    // CheapShark exige User-Agent descritivo para não ser bloqueado
    private static final String USER_AGENT = "idle-app/1.0 (android; github.com/idle-app)";

    public static Retrofit getClient() {
        OkHttpClient httpClient = new OkHttpClient.Builder()
                .addInterceptor(chain -> {
                    Request req = chain.request().newBuilder()
                            .header("User-Agent", USER_AGENT)
                            .build();
                    return chain.proceed(req);
                })
                .build();

        return new Retrofit.Builder()
                .baseUrl(BASE_URL)
                .client(httpClient)
                .addConverterFactory(GsonConverterFactory.create())
                .build();
    }
}