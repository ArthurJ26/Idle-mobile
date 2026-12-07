package com.example.idle.dados.remoto.cheapshark;

import java.util.List;
import retrofit2.Call;
import retrofit2.http.GET;

import com.example.idle.dados.modelo.Promocao;

public interface ServicoCheapShark {

    @GET("deals")
    Call<List<Promocao>> getPromocoes();
}