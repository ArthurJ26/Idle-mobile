package com.example.idle.dados.modelo;

import java.util.List;

public class Avaliacao {

    public String id;

    public String userId;
    public String nomeUsuario;

    public String fotoUsuario;

    public int jogoId;

    public String jogoNome;
    public String jogoCapa;

    public float nota;

    public String texto;

    public int curtidas;

    // 🔥 NOVO
    public List<String> usuariosCurtiram;

    // Usuários que já denunciaram esta publicação (evita denúncia duplicada)
    public List<String> usuariosQueDenunciaram;

    public long timestamp;

    public Avaliacao() {
    }
}