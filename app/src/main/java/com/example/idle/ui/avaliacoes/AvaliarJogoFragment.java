package com.example.idle.ui.avaliacoes;

import android.os.Bundle;
import android.view.*;
import android.widget.*;

import androidx.fragment.app.Fragment;

import com.bumptech.glide.Glide;
import com.example.idle.R;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Map;

public class AvaliarJogoFragment extends Fragment {

    private ImageView imageJogo;
    private TextView  textNomeJogo;
    private RatingBar ratingBar;
    private EditText  editComentario;
    private Button    btnPostar;

    private String jogoNome;
    private String jogoCapa;
    private int    jogoId;

    private static final int MAX_COMENTARIO = 500;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {

        View view = inflater.inflate(R.layout.fragment_avaliar_jogo, container, false);

        imageJogo      = view.findViewById(R.id.imageJogo);
        textNomeJogo   = view.findViewById(R.id.textNomeJogo);
        ratingBar      = view.findViewById(R.id.ratingBar);
        editComentario = view.findViewById(R.id.editComentario);
        btnPostar      = view.findViewById(R.id.btnPostar);

        if (getArguments() != null) {
            jogoNome = getArguments().getString("jogoNome");
            jogoCapa = getArguments().getString("jogoCapa");
            jogoId   = getArguments().getInt("jogoId");
        }

        textNomeJogo.setText(jogoNome);

        // Normaliza URL (Steam direto, IGDB converte para melhor qualidade)
        String capaDisplay = jogoCapa != null && jogoCapa.startsWith("//")
                ? "https:" + jogoCapa : jogoCapa;
        Glide.with(requireContext()).load(capaDisplay).into(imageJogo);

        btnPostar.setOnClickListener(v -> postar());

        return view;
    }

    private void postar() {

        editComentario.setError(null);

        float nota    = ratingBar.getRating();
        String texto  = editComentario.getText().toString().trim();

        boolean valido = true;

        if (nota == 0) {
            Toast.makeText(getContext(), "Selecione uma nota antes de publicar", Toast.LENGTH_SHORT).show();
            valido = false;
        }

        if (texto.isEmpty()) {
            editComentario.setError("Escreva um comentário sobre o jogo");
            if (valido) editComentario.requestFocus();
            valido = false;
        } else if (texto.length() < 10) {
            editComentario.setError("Comentário muito curto (mínimo 10 caracteres)");
            if (valido) editComentario.requestFocus();
            valido = false;
        } else if (texto.length() > MAX_COMENTARIO) {
            editComentario.setError("Comentário muito longo (máximo " + MAX_COMENTARIO + " caracteres)");
            if (valido) editComentario.requestFocus();
            valido = false;
        }

        if (!valido) return;

        String uid = FirebaseAuth.getInstance().getUid();
        btnPostar.setEnabled(false);
        btnPostar.setText("Publicando...");

        FirebaseFirestore.getInstance()
                .collection("usuarios")
                .document(uid)
                .get()
                .addOnSuccessListener(userDoc -> {

                    String nome = userDoc.getString("nome");
                    String foto = userDoc.getString("foto");

                    Map<String, Object> avaliacao = new HashMap<>();
                    avaliacao.put("userId",       uid);
                    avaliacao.put("nomeUsuario",  nome != null ? nome : "Usuário");
                    avaliacao.put("fotoUsuario",  foto != null ? foto : "");
                    avaliacao.put("jogoId",       jogoId);
                    avaliacao.put("jogoNome",     jogoNome);
                    avaliacao.put("jogoCapa",     jogoCapa);
                    avaliacao.put("nota",         nota);
                    avaliacao.put("texto",        texto);
                    avaliacao.put("curtidas",     0);
                    avaliacao.put("timestamp",    System.currentTimeMillis());

                    FirebaseFirestore.getInstance()
                            .collection("avaliacoes")
                            .add(avaliacao)
                            .addOnSuccessListener(doc -> {
                                Toast.makeText(getContext(), "Avaliação publicada!", Toast.LENGTH_SHORT).show();
                                requireActivity().getSupportFragmentManager().popBackStack();
                            })
                            .addOnFailureListener(e -> {
                                btnPostar.setEnabled(true);
                                btnPostar.setText("Publicar");
                                Toast.makeText(getContext(), "Erro ao publicar. Tente novamente", Toast.LENGTH_SHORT).show();
                            });
                })
                .addOnFailureListener(e -> {
                    btnPostar.setEnabled(true);
                    btnPostar.setText("Publicar");
                    Toast.makeText(getContext(), "Erro ao buscar seus dados. Tente novamente", Toast.LENGTH_SHORT).show();
                });
    }
}
