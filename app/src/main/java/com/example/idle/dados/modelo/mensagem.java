package com.example.idle.dados.modelo;

public class mensagem {

    public String id;
    public String remetenteId;
    public String texto;
    public long timestamp;

    // Construtor vazio obrigatório
    public mensagem() {}

    public mensagem(String remetenteId, String texto, long timestamp) {
        this.remetenteId = remetenteId;
        this.texto = texto;
        this.timestamp = timestamp;
    }
}