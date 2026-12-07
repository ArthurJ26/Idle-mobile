package com.example.idle.dados.remoto.igdb;

import com.example.idle.dados.modelo.JogoIGDB;

import java.util.List;

import okhttp3.RequestBody;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.Header;
import retrofit2.http.POST;

public interface IGDBApi {

    @POST("games")
    Call<List<JogoIGDB>> listarJogos(
            @Header("Client-ID") String clientId,
            @Header("Authorization") String token,
            @Body RequestBody body
    );
}