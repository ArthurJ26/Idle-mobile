package com.example.idle.dados.remoto.steam;

import com.example.idle.BuildConfig;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

public class ClienteSteam {

    private static final String BASE_URL = "https://api.steampowered.com/";

    public static final String API_KEY = BuildConfig.STEAM_API_KEY;

    private static Retrofit retrofit;

    public static Retrofit getClient() {
        if (retrofit == null) {
            retrofit = new Retrofit.Builder()
                    .baseUrl(BASE_URL)
                    .addConverterFactory(GsonConverterFactory.create())
                    .build();
        }
        return retrofit;
    }
}
