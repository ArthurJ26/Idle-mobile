package com.example.idle.utils;

import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import com.example.idle.R;
import com.google.firebase.database.ValueEventListener;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;

/**
 * Utilitário central para status de presença.
 *
 * - "online" / "offline"   → controlados automaticamente pelo PresenceManager
 *                             (Realtime Database), refletindo se o app está
 *                             aberto e conectado ou não.
 * - "nao_perturbe"         → controlado manualmente pelo usuário (flag
 *                             "naoPerturbe" no documento do Firestore) e
 *                             tem prioridade sobre o estado automático.
 */
public class StatusUsuario {

    public static final String ONLINE   = "online";
    public static final String OFFLINE  = "offline";
    public static final String OCUPADO  = "nao_perturbe";

    public static String label(String status) {
        if (status == null) return "Offline";
        switch (status) {
            case ONLINE:  return "Online";
            case OCUPADO: return "Não perturbe";
            default:      return "Offline";
        }
    }

    /** "Online", "Não perturbe", "Online recentemente" ou "Offline há x ..." */
    public static String labelDetalhado(String status, long ultimaVez) {
        if (ONLINE.equals(status))  return "Online";
        if (OCUPADO.equals(status)) return "Não perturbe";
        if (ultimaVez <= 0) return "Offline";
        long min = Math.max(0, (System.currentTimeMillis() - ultimaVez) / 60000);
        if (min < 60) return "Online recentemente";
        long h = min / 60;
        if (h < 24) return "Offline há " + h + (h == 1 ? " hora" : " horas");
        long d = h / 24;
        return "Offline há " + d + (d == 1 ? " dia" : " dias");
    }

    public static int corDrawable(String status) {
        if (status == null) return R.drawable.status_offline;
        switch (status) {
            case ONLINE:  return R.drawable.status_online;
            case OCUPADO: return R.drawable.status_ocupado;
            default:      return R.drawable.status_offline;
        }
    }

    public static void aplicarBadge(ImageView badge, String status) {
        if (badge == null) return;
        badge.setImageResource(corDrawable(status));
        badge.setVisibility(View.VISIBLE);
    }

    public static String normalizar(String status) {
        if (status == null || status.isEmpty()) return OFFLINE;
        return status;
    }

    // ────────────────────────────────────────────────────────────────────
    // Observador combinado: mescla o flag manual "naoPerturbe" (Firestore)
    // com o estado automático online/offline (Realtime Database) e aplica
    // o resultado final num ImageView (badge) e, opcionalmente, num
    // TextView (label textual).
    // ────────────────────────────────────────────────────────────────────

    public static class Observador {
        private ListenerRegistration firestoreListener;
        private ValueEventListener   rtdbListener;
        private String uid;

        private boolean naoPerturbe = false;
        private String  estadoRtdb  = OFFLINE;
        private long    ultimaVez   = 0L;
        private boolean detalhado   = false;

        private ImageView badge;
        private TextView  label;

        private void recalcular() {
            String statusFinal = naoPerturbe ? OCUPADO : estadoRtdb;
            if (badge != null) aplicarBadge(badge, statusFinal);
            if (label != null) {
                label.setText(detalhado ? labelDetalhado(statusFinal, ultimaVez) : label(statusFinal));
                if (detalhado) label.setVisibility(View.VISIBLE);
            }
        }

        public void parar() {
            if (firestoreListener != null) firestoreListener.remove();
            if (uid != null) PresenceManager.pararEscuta(uid, rtdbListener);
        }
    }

    /** Observa o status combinado de um usuário e aplica no badge/label indicados */
    public static Observador observar(String uid, ImageView badge, TextView label) {
        return observar(uid, badge, label, false);
    }

    /** Se detalhado=true, o label mostra "Online recentemente" / "Offline há x dias". */
    public static Observador observar(String uid, ImageView badge, TextView label, boolean detalhado) {
        Observador obs = new Observador();
        obs.detalhado = detalhado;
        obs.uid   = uid;
        obs.badge = badge;
        obs.label = label;

        obs.recalcular(); // mostra "offline" já, até chegarem os dados reais

        // 1) Flag manual "Não perturbe" — vem do Firestore, em tempo real
        obs.firestoreListener = FirebaseFirestore.getInstance()
                .collection("usuarios").document(uid)
                .addSnapshotListener((doc, error) -> {
                    if (error != null || doc == null || !doc.exists()) return;
                    Boolean np = doc.getBoolean("naoPerturbe");
                    obs.naoPerturbe = np != null && np;
                    obs.recalcular();
                });

        // 2) Estado automático online/offline — vem do Realtime Database
        obs.rtdbListener = PresenceManager.escutarEstado(uid, (state, last) -> {
            obs.estadoRtdb = normalizar(state);
            obs.ultimaVez = last;
            obs.recalcular();
        });

        return obs;
    }
}
