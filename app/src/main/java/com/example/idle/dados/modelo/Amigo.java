package com.example.idle.dados.modelo;

public class Amigo {

    public String id;
    public String nome;
    public String foto; // base64

    public Amigo() {}

    public Amigo(String id, String nome) {
        this.id = id;
        this.nome = nome;
        this.foto = "";
    }

    public Amigo(String id, String nome, String foto) {
        this.id = id;
        this.nome = nome;
        this.foto = foto != null ? foto : "";
    }
}
