package com.example.idle.utils;

import android.content.Context;
import android.content.SharedPreferences;

import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Map;

/**
 * Registra um "acesso" (sessão de uso) na coleção "acessos" para alimentar
 * os gráficos de volume e picos de uso do painel administrativo.
 * No máximo 1 registro a cada 30 minutos por usuário neste aparelho.
 */
public class AcessoLogger {

    private static final long INTERVALO_MS = 30L * 60 * 1000;

    private AcessoLogger() {}

    public static void registrar(Context ctx, String uid) {
        if (ctx == null || uid == null || uid.isEmpty()) return;
        try {
            SharedPreferences p = ctx.getApplicationContext()
                    .getSharedPreferences("idle_acessos", Context.MODE_PRIVATE);
            String chave = "ultimo_" + uid;
            long agora = System.currentTimeMillis();
            if (agora - p.getLong(chave, 0L) < INTERVALO_MS) return;
            p.edit().putLong(chave, agora).apply();

            Map<String, Object> acesso = new HashMap<>();
            acesso.put("uid", uid);
            acesso.put("timestamp", agora);
            FirebaseFirestore.getInstance().collection("acessos").add(acesso);
        } catch (Exception ignored) {
            // métrica é opcional: nunca deve derrubar o app
        }
    }
}
