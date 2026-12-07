package com.example.idle.dados.modelo;

import java.util.List;

public class conversa {

    public String id;
    public String nomeUsuario;
    public String ultimaMensagem;
    public long timestamp;
    public String usuarioId;

    // 🔥 ADIÇÕES (NÃO REMOVE NADA)
    public String nomeGrupo;
    public List<String> participantes;

    public conversa() {
        // necessário para Firebase
    }

    // 🔥 construtor principal
    public conversa(String nomeUsuario, String ultimaMensagem, long timestamp) {
        this.nomeUsuario = nomeUsuario;
        this.ultimaMensagem = ultimaMensagem;
        this.timestamp = timestamp;
    }

    // 🔥 construtor extra (resolve seu erro)
    public conversa(String id) {
        this.id = id;
    }

    // 🔥 NOVO CONSTRUTOR PARA GRUPO
    public conversa(String nomeGrupo, List<String> participantes) {
        this.nomeGrupo = nomeGrupo;
        this.participantes = participantes;
    }

    // getters (boa prática)
    public String getNomeUsuario() {
        return nomeUsuario;
    }

    public String getUltimaMensagem() {
        return ultimaMensagem;
    }

    // 🔥 NOVOS GETTERS
    public String getNomeGrupo() {
        if (nomeGrupo == null || nomeGrupo.isEmpty()) {
            return "Chat";
        }
        return nomeGrupo;
    }

    public List<String> getParticipantes() {
        return participantes;
    }
}