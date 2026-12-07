package com.example.idle.dados.modelo;

/**
 * Representa uma denúncia registrada por um usuário sobre uma publicação
 * (avaliação) na Comunidade. Corresponde ao caso de uso "Registrar Denúncias"
 * (ator Usuário) e serve de base para o caso de uso "Moderar Denúncias"
 * (ator Admin), que futuramente poderá consultar a coleção "denuncias".
 */
public class Denuncia {

    public String id;

    public String avaliacaoId;
    public String avaliacaoTexto;
    public String jogoNome;

    public String autorId;      // Dono da publicação denunciada
    public String autorNome;

    public String denuncianteId;
    public String denuncianteNome;

    public String motivo;       // Ex.: "Spam", "Conteúdo ofensivo", ...
    public String status;       // "pendente", "revisada", "removida"

    public long timestamp;

    public Denuncia() {
    }
}
