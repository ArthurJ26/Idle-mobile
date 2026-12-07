package com.example.idle.dados.modelo;

/**
 * Representa uma notificação de interação recebida por um usuário.
 * Corresponde ao caso de uso "Notificar Interações" (ator Usuário).
 * Armazenada em usuarios/{destinatarioId}/notificacoes/{id}.
 */
public class Notificacao {

    // Tipos de notificação suportados
    public static final String TIPO_CURTIDA_POST       = "curtida_post";
    public static final String TIPO_CURTIDA_COMENTARIO  = "curtida_comentario";
    public static final String TIPO_COMENTARIO          = "comentario";
    public static final String TIPO_PEDIDO_AMIZADE      = "pedido_amizade";
    public static final String TIPO_AMIZADE_ACEITA      = "amizade_aceita";
    public static final String TIPO_CONVITE_EQUIPE      = "convite_equipe";

    public String id;

    public String tipo;

    public String remetenteId;
    public String remetenteNome;
    public String remetenteFoto;

    public String destinatarioId;

    /** id do post, chat, equipe etc. relacionado (para navegar ao tocar) */
    public String referenciaId;

    public String mensagem;

    public boolean lida;

    public long timestamp;

    public Notificacao() {
    }
}
