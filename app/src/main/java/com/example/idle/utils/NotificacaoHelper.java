package com.example.idle.utils;

import com.example.idle.dados.modelo.Notificacao;
import com.google.firebase.firestore.FirebaseFirestore;

/**
 * Ponto único para criação de notificações de interação (curtidas,
 * comentários, pedidos de amizade, convites de equipe...).
 * Implementa o caso de uso "Notificar Interações".
 */
public class NotificacaoHelper {

    private NotificacaoHelper() {}

    public static void criar(String destinatarioId, String tipo,
                              String remetenteId, String remetenteNome, String remetenteFoto,
                              String referenciaId, String mensagem) {

        // Não notifica o próprio usuário sobre uma ação feita por ele mesmo
        if (destinatarioId == null || destinatarioId.isEmpty()) return;
        if (destinatarioId.equals(remetenteId)) return;

        Notificacao n = new Notificacao();
        n.tipo            = tipo;
        n.remetenteId     = remetenteId;
        n.remetenteNome   = remetenteNome != null ? remetenteNome : "Jogador";
        n.remetenteFoto   = null; // foto é buscada ao vivo no perfil (evita docs enormes)
        n.destinatarioId  = destinatarioId;
        n.referenciaId    = referenciaId;
        n.mensagem        = mensagem;
        n.lida            = false;
        n.timestamp       = System.currentTimeMillis();

        FirebaseFirestore.getInstance()
                .collection("usuarios").document(destinatarioId)
                .collection("notificacoes")
                .add(n);
    }
}
