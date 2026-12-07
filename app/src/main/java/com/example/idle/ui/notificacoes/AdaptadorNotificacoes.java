package com.example.idle.ui.notificacoes;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.util.Base64;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.idle.R;
import com.example.idle.dados.modelo.Notificacao;

import java.text.SimpleDateFormat;
import java.util.List;
import java.util.Locale;

public class AdaptadorNotificacoes
        extends RecyclerView.Adapter<AdaptadorNotificacoes.ViewHolder> {

    public interface OnNotificacaoClick { void onClick(Notificacao n); }

    private final List<Notificacao> lista;
    private final OnNotificacaoClick callback;

    public AdaptadorNotificacoes(List<Notificacao> lista, OnNotificacaoClick callback) {
        this.lista = lista;
        this.callback = callback;
    }

    @NonNull @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_notificacao, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder h, int position) {
        Notificacao n = lista.get(position);

        String nome = n.remetenteNome != null ? n.remetenteNome : "Jogador";
        String msg  = n.mensagem != null ? n.mensagem : "";
        h.textMensagem.setText(nome + " " + msg);

        h.textTempo.setText(formatarTempo(n.timestamp));

        h.indicador.setVisibility(n.lida ? View.INVISIBLE : View.VISIBLE);

        h.imageRemetente.setImageResource(android.R.drawable.sym_def_app_icon);
        h.imageRemetente.setTag(n.remetenteId);
        if (n.remetenteId != null && !n.remetenteId.isEmpty()) {
            com.google.firebase.firestore.FirebaseFirestore.getInstance()
                    .collection("usuarios").document(n.remetenteId).get()
                    .addOnSuccessListener(doc -> {
                        if (!n.remetenteId.equals(h.imageRemetente.getTag())) return; // view reciclada
                        String foto = doc.getString("foto");
                        if (foto != null && !foto.isEmpty()) {
                            Bitmap bmp = base64ToBitmap(foto);
                            if (bmp != null) h.imageRemetente.setImageBitmap(bmp);
                        }
                    });
        }

        h.itemView.setOnClickListener(v -> {
            if (callback != null) callback.onClick(n);
        });
    }

    @Override public int getItemCount() { return lista.size(); }

    static class ViewHolder extends RecyclerView.ViewHolder {
        ImageView imageRemetente;
        TextView  textMensagem, textTempo;
        View      indicador;

        ViewHolder(@NonNull View v) {
            super(v);
            imageRemetente = v.findViewById(R.id.imageRemetente);
            textMensagem   = v.findViewById(R.id.textMensagem);
            textTempo      = v.findViewById(R.id.textTempo);
            indicador      = v.findViewById(R.id.indicadorNaoLida);
        }
    }

    private Bitmap base64ToBitmap(String b64) {
        try {
            byte[] b = Base64.decode(b64, Base64.DEFAULT);
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inSampleSize = 4; // miniatura: evita OutOfMemory com fotos grandes
            return BitmapFactory.decodeByteArray(b, 0, b.length, o);
        } catch (Exception e) { return null; }
    }

    private String formatarTempo(long timestamp) {
        long diffMs = System.currentTimeMillis() - timestamp;
        long min = diffMs / 60000;
        if (min < 1)  return "agora";
        if (min < 60) return min + " min atrás";
        long horas = min / 60;
        if (horas < 24) return horas + "h atrás";
        long dias = horas / 24;
        if (dias < 7) return dias + "d atrás";
        return new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(timestamp);
    }
}
