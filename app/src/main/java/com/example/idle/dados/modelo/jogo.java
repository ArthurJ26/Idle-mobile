package com.example.idle.dados.modelo;

public class jogo {

    public String id;
    public String nome;
    public String genero;
    public String imagemUrl;
    public double avaliacao;

    public jogo() {}

    public jogo(String nome, String genero) {
        this.nome = nome;
        this.genero = genero;
        this.avaliacao = 0;
    }
}