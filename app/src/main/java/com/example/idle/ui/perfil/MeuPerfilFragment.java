package com.example.idle.ui.perfil;

import android.app.AlertDialog;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.text.InputType;
import android.util.Base64;
import android.view.*;
import android.widget.*;

import androidx.fragment.app.Fragment;

import com.example.idle.R;
import com.example.idle.utils.StatusUsuario;
import com.example.idle.ui.autenticacao.LoginFragment;
import com.example.idle.ui.avaliacoes.MinhasAvaliacoesFragment;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;

public class MeuPerfilFragment extends Fragment {

    private TextView  textNome, textBio, textStatus;
    private ImageView imagePerfil, badgeStatusPerfil;
    private Button    btnTrocarFoto, btnLogout, btnAdicionarAmigo,
                      btnListaAmigos, btnMinhasAvaliacoes, btnSteam;

    private FirebaseAuth      auth;
    private FirebaseFirestore db;
    private ListenerRegistration listener;
    private com.example.idle.utils.StatusUsuario.Observador statusObservador;

    private TextView textHintFoto;
    private String steamIdAtual = "";

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {

        View view = inflater.inflate(R.layout.fragment_meu_perfil, container, false);

        textNome            = view.findViewById(R.id.textNome);
        textBio             = view.findViewById(R.id.textBio);
        textStatus          = view.findViewById(R.id.textStatus);
        imagePerfil         = view.findViewById(R.id.imagePerfil);
        badgeStatusPerfil   = view.findViewById(R.id.badgeStatusPerfil);
        btnTrocarFoto       = view.findViewById(R.id.btnTrocarFoto);
        btnLogout           = view.findViewById(R.id.btnLogout);
        btnAdicionarAmigo   = view.findViewById(R.id.btnAdicionarAmigo);
        btnListaAmigos      = view.findViewById(R.id.btnListaAmigos);
        btnMinhasAvaliacoes = view.findViewById(R.id.btnMinhasAvaliacoes);
        btnSteam            = view.findViewById(R.id.btnSteam);
        textHintFoto        = view.findViewById(R.id.textHintFoto);

        auth = FirebaseAuth.getInstance();
        db   = FirebaseFirestore.getInstance();

        escutarDados();

        btnTrocarFoto.setOnClickListener(v       -> navegar(new EditarPerfilFragment()));
        // Foto (ou placeholder) e ícone de câmera levam à edição do perfil
        imagePerfil.setOnClickListener(v -> navegar(new EditarPerfilFragment()));
        view.findViewById(R.id.badgeCamera).setOnClickListener(v -> navegar(new EditarPerfilFragment()));
        btnAdicionarAmigo.setOnClickListener(v   -> navegar(new AdicionarAmigoFragment()));
        btnListaAmigos.setOnClickListener(v      -> navegar(new ListaAmigosFragment()));
        btnMinhasAvaliacoes.setOnClickListener(v -> navegar(new MinhasAvaliacoesFragment()));
        btnLogout.setOnClickListener(v -> logout());
        btnSteam.setOnClickListener(v -> gerenciarSteam());

        return view;
    }

    private void escutarDados() {
        String uid = auth.getCurrentUser().getUid();

        // Observador combinado de status (naoPerturbe + online/offline automático)
        statusObservador = StatusUsuario.observar(uid, badgeStatusPerfil, textStatus);

        listener = db.collection("usuarios").document(uid)
                .addSnapshotListener((doc, error) -> {
                    if (error != null || doc == null || !doc.exists()) return;

                    String nome = doc.getString("nome");
                    String bio  = doc.getString("bio");
                    String foto = doc.getString("foto");
                    steamIdAtual = doc.getString("steamId") != null
                            ? doc.getString("steamId") : "";

                    textNome.setText(nome != null ? nome : "Sem nome");
                    textBio.setText(bio  != null && !bio.isEmpty() ? bio : "Sem bio");



                    Bitmap bmp = (foto != null && !foto.isEmpty()) ? base64ToBitmap(foto) : null;
                    if (bmp != null) imagePerfil.setImageBitmap(bmp);
                    else imagePerfil.setImageResource(R.drawable.ic_profile_placeholder);
                    textHintFoto.setVisibility(bmp == null ? View.VISIBLE : View.GONE);

                    atualizarBtnSteam();
                });
    }

    // ─── Steam ────────────────────────────────────────────────────
    private void atualizarBtnSteam() {
        boolean integrado = steamIdAtual != null && !steamIdAtual.isEmpty();
        btnSteam.setText(integrado ? "Desconectar Steam" : "Integrar Steam");
    }

    private void gerenciarSteam() {
        boolean integrado = steamIdAtual != null && !steamIdAtual.isEmpty();
        if (integrado) {
            // Desconectar
            new AlertDialog.Builder(requireContext())
                    .setTitle("Desconectar Steam")
                    .setMessage("Deseja remover a integração com a sua conta Steam?")
                    .setPositiveButton("Desconectar", (d, w) -> {
                        String uid = auth.getCurrentUser().getUid();
                        db.collection("usuarios").document(uid)
                                .update("steamId", "")
                                .addOnSuccessListener(u ->
                                        Toast.makeText(getContext(),
                                                "Steam desconectada", Toast.LENGTH_SHORT).show());
                    })
                    .setNegativeButton("Cancelar", null).show();
        } else {
            // Integrar — pede o Steam64 ID
            LinearLayout box = new LinearLayout(requireContext());
            box.setOrientation(LinearLayout.VERTICAL);
            box.setPadding(56, 24, 56, 8);
            TextView info = new TextView(requireContext());
            info.setText("Mostre seus jogos mais jogados e conquistas recentes no seu perfil.\n\n"
                    + "1. Acesse steamid.io e busque seu perfil\n"
                    + "2. Copie o número \"steamID64\"\n"
                    + "3. Cole abaixo\n\n"
                    + "Seu perfil Steam precisa estar público.");
            info.setTextSize(14f);
            info.setTextColor(0xFF444444);
            box.addView(info);
            EditText input = new EditText(requireContext());
            input.setHint("Steam64 ID (76561198…)");
            input.setInputType(InputType.TYPE_CLASS_NUMBER);
            box.addView(input);

            new AlertDialog.Builder(requireContext())
                    .setTitle("Integrar perfil Steam")
                    .setView(box)
                    .setPositiveButton("Salvar", (d, w) -> {
                        String sid = input.getText().toString().trim();
                        if (sid.isEmpty()) {
                            Toast.makeText(getContext(), "ID inválido", Toast.LENGTH_SHORT).show();
                            return;
                        }
                        String uid = auth.getCurrentUser().getUid();
                        db.collection("usuarios").document(uid)
                                .update("steamId", sid)
                                .addOnSuccessListener(u ->
                                        Toast.makeText(getContext(),
                                                "Steam integrada!", Toast.LENGTH_SHORT).show());
                    })
                    .setNegativeButton("Cancelar", null).show();
        }
    }

    // ─── Helpers ──────────────────────────────────────────────────
    private Bitmap base64ToBitmap(String b64) {
        try { byte[] b = Base64.decode(b64, Base64.DEFAULT);
              return BitmapFactory.decodeByteArray(b, 0, b.length);
        } catch (Exception e) { return null; }
    }

    private void navegar(Fragment fragment) {
        requireActivity().getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.nav_host, fragment)
                .addToBackStack(null).commit();
    }

    private void logout() {
        auth.signOut();
        requireActivity().getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.nav_host, new LoginFragment()).commit();
    }

    @Override public void onDestroyView() {
        super.onDestroyView();
        if (listener != null) listener.remove();
        if (statusObservador != null) statusObservador.parar();
    }
}
