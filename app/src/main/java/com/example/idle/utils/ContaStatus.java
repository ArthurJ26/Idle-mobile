package com.example.idle.utils;

import com.google.firebase.firestore.DocumentSnapshot;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * Lê as punições aplicadas pelo painel administrativo
 * (campos statusConta / suspensoAte / motivoPenalidade em usuarios/{uid}).
 */
public class ContaStatus {

    private ContaStatus() {}

    /** Retorna a mensagem de bloqueio, ou null se a conta pode usar o app. */
    public static String motivoBloqueio(DocumentSnapshot doc) {
        if (doc == null || !doc.exists()) return null;
        String status = doc.getString("statusConta");
        if (status == null) return null;

        String motivo = doc.getString("motivoPenalidade");
        String extra = (motivo != null && !motivo.isEmpty()) ? "\n\nMotivo: " + motivo : "";

        if ("banido".equals(status))
            return "Sua conta foi banida por violar as regras da comunidade." + extra;

        if ("suspenso".equals(status)) {
            Long ate = doc.getLong("suspensoAte");
            long agora = System.currentTimeMillis();
            if (ate == null || ate <= 0) return "Sua conta está suspensa." + extra;
            if (ate > agora) {
                String data = new SimpleDateFormat("dd/MM/yyyy 'às' HH:mm", Locale.getDefault())
                        .format(new Date(ate));
                return "Sua conta está suspensa até " + data + "." + extra;
            }
        }
        return null; // ativo, ou suspensão já expirada
    }
}
