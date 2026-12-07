package com.example.idle.dados.remoto.news;

import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.Query;

public interface ServicoNoticias {

    @GET("everything")
    Call<RespostaNoticias> buscarNoticias(
            @Query("q") String termo,
            @Query("language") String idioma,
            @Query("apiKey") String apiKey
    );
}