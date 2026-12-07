package com.example.idle.utils;

import android.util.Log;

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ServerValue;
import com.google.firebase.database.ValueEventListener;

import java.util.HashMap;
import java.util.Map;

/**
 * Sistema de presença automática (online/offline) usando Firebase Realtime
 * Database. Diferente do Firestore, o RTDB tem o recurso onDisconnect(),
 * que é executado pelo PRÓPRIO SERVIDOR quando o cliente se desconecta —
 * seja fechando o app, perdendo internet, ou tendo o processo encerrado
 * à força. Isso garante que o status "offline" seja setado mesmo quando
 * o app não teve chance de rodar nenhum código antes de cair.
 *
 * Estrutura no Realtime Database:
 *   /status/{uid}/state        → "online" | "offline"
 *   /status/{uid}/last_changed → timestamp do servidor
 */
public class PresenceManager {

    private static final String TAG = "PresenceManager";

    private static DatabaseReference myStatusRef;
    private static DatabaseReference connectedRef;
    private static ValueEventListener connectedListener;

    private static Map<String, Object> dados(String state) {
        Map<String, Object> m = new HashMap<>();
        m.put("state", state);
        m.put("last_changed", ServerValue.TIMESTAMP);
        return m;
    }

    /**
     * Inicia a presença do usuário logado. Pode ser chamado várias vezes
     * (login, reabertura do app): sempre descarta o listener anterior para
     * não duplicar nem marcar o usuário errado como online.
     */
    public static void iniciar(String uid) {
        if (uid == null || uid.isEmpty()) return;
        parar(false);

        try {
            FirebaseDatabase db = FirebaseDatabase.getInstance();
            final DatabaseReference ref = db.getReference("status").child(uid);
            myStatusRef = ref;
            connectedRef = db.getReference(".info/connected");

            connectedListener = new ValueEventListener() {
                @Override
                public void onDataChange(DataSnapshot snapshot) {
                    Boolean connected = snapshot.getValue(Boolean.class);
                    if (connected == null || !connected) return;
                    // Se o servidor perder este cliente, grava offline sozinho
                    ref.onDisconnect().setValue(dados("offline"))
                            .addOnCompleteListener(task -> {
                                if (ref == myStatusRef) ref.setValue(dados("online"));
                            });
                }

                @Override
                public void onCancelled(DatabaseError error) {
                    Log.w(TAG, "Listener de presença cancelado: " + error.getMessage());
                }
            };
            connectedRef.addValueEventListener(connectedListener);
        } catch (Exception e) {
            Log.w(TAG, "Presença automática indisponível: " + e.getMessage());
        }
    }

    /** App voltou ao primeiro plano. */
    public static void marcarOnline() {
        if (myStatusRef != null) myStatusRef.setValue(dados("online"));
    }

    /** App foi para segundo plano / logout. */
    public static void marcarOffline() {
        if (myStatusRef != null) myStatusRef.setValue(dados("offline"));
    }

    /** Logout: marca offline e desliga totalmente a presença desta conta. */
    public static void parar() { parar(true); }

    private static void parar(boolean gravarOffline) {
        try {
            if (gravarOffline) marcarOffline();
            if (connectedRef != null && connectedListener != null)
                connectedRef.removeEventListener(connectedListener);
        } catch (Exception ignored) {}
        connectedListener = null;
        connectedRef = null;
        myStatusRef = null;
    }

    /**
     * Escuta em tempo real o estado online/offline de um usuário (RTDB).
     * Retorna o listener para poder remover depois (evitar leak).
     */
    public interface OnStateChanged { void onChanged(String state, long lastChanged); }

    public static ValueEventListener escutarEstado(String uid, OnStateChanged callback) {
        DatabaseReference ref = FirebaseDatabase.getInstance()
                .getReference("status").child(uid);

        ValueEventListener listener = new ValueEventListener() {
            @Override
            public void onDataChange(DataSnapshot snapshot) {
                String state = snapshot.child("state").getValue(String.class);
                Long last = snapshot.child("last_changed").getValue(Long.class);
                callback.onChanged(state != null ? state : "offline", last != null ? last : 0L);
            }
            @Override
            public void onCancelled(DatabaseError error) {
                callback.onChanged("offline", 0L);
            }
        };
        ref.addValueEventListener(listener);
        return listener;
    }

    public static void pararEscuta(String uid, ValueEventListener listener) {
        if (uid == null || listener == null) return;
        try {
            FirebaseDatabase.getInstance()
                    .getReference("status").child(uid)
                    .removeEventListener(listener);
        } catch (Exception ignored) {}
    }
}
