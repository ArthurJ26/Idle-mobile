package com.example.idle.dados.modelo;

import com.google.gson.annotations.SerializedName;

public class JogoApi {

    // ID do jogo na API
    public int id;

    // Nome do jogo
    public String name;

    // URL da imagem de fundo
    @SerializedName("background_image")
    public String imagem;

    // Avaliação média
    public double rating;

    // Data de lançamento
    @SerializedName("released")
    public String dataLancamento;

    // Construtor vazio (OBRIGATÓRIO para Retrofit)
    public JogoApi() {}

    // Construtor opcional
    public JogoApi(int id, String name, String imagem, double rating) {
        this.id = id;
        this.name = name;
        this.imagem = imagem;
        this.rating = rating;
    }
}