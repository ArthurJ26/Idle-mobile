package com.example.idle.utils;

import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Regras centralizadas de equipe: entrada/saída de membros mantém sempre
 * sincronizados a equipe, o perfil do usuário e o chat do time (criado
 * automaticamente, sem botão).
 */
public class EquipeHelper {

    private EquipeHelper() {}

    /** Adiciona o usuário à equipe, para a busca por time e garante o chat. */
    public static void entrar(String equipeId, String uid, Runnable aoConcluir) {
        FirebaseFirestore db = FirebaseFirestore.getInstance();

        // Quem entrou numa equipe deixa de procurar time
        Map<String, Object> user = new HashMap<>();
        user.put("procurandoEquipe", false);
        user.put("jogoQueEstouBuscando", "");
        user.put("modoProcurando", "");
        db.collection("usuarios").document(uid).update(user);

        db.collection("equipes").document(equipeId)
                .update("membros", FieldValue.arrayUnion(uid))
                .addOnSuccessListener(u -> {
                    sincronizarChat(equipeId);
                    if (aoConcluir != null) aoConcluir.run();
                });
    }

    /** Remove o usuário da equipe e do chat do time. */
    public static void sair(String equipeId, String uid) {
        FirebaseFirestore db = FirebaseFirestore.getInstance();
        db.collection("equipes").document(equipeId)
                .update("membros", FieldValue.arrayRemove(uid))
                .addOnSuccessListener(u -> sincronizarChat(equipeId));
    }

    /**
     * Cria o chat do time se não existir; se existir, alinha os
     * participantes com os membros atuais. Também marca "fechada" quando cheio.
     */
    public static void sincronizarChat(String equipeId) {
        FirebaseFirestore db = FirebaseFirestore.getInstance();
        db.collection("equipes").document(equipeId).get().addOnSuccessListener(eq -> {
            if (!eq.exists()) return;
            List<String> membros = new ArrayList<>();
            Object raw = eq.get("membros");
            if (raw instanceof List) for (Object o : (List<?>) raw) membros.add(String.valueOf(o));
            Long max = eq.getLong("maxJogadores");
            db.collection("equipes").document(equipeId)
                    .update("fechada", max != null && max > 0 && membros.size() >= max);

            db.collection("conversas").whereEqualTo("equipeId", equipeId).get()
                    .addOnSuccessListener(q -> {
                        if (q.isEmpty()) {
                            if (membros.isEmpty()) return;
                            Map<String, Object> c = new HashMap<>();
                            c.put("nomeGrupo", eq.getString("nomeEquipe"));
                            c.put("participantes", membros);
                            c.put("ultimaMensagem", "Equipe criada! Bem-vindos ao grupo.");
                            c.put("timestamp", System.currentTimeMillis());
                            c.put("equipeId", equipeId);
                            db.collection("conversas").add(c);
                        } else {
                            q.getDocuments().get(0).getReference().update("participantes", membros);
                        }
                    });
        });
    }
}
