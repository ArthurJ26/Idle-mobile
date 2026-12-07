package com.example.idle.ui.perfil;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.util.Base64;
import android.view.*;
import android.widget.*;

import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.idle.R;
import com.example.idle.utils.StatusUsuario;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;

public class EditarPerfilFragment extends Fragment {

    private ImageView imagePerfil;
    private TextView textNome;
    private EditText editBio;
    private Button btnSalvar, btnMudarStatus;

    private FirebaseAuth auth;
    private FirebaseFirestore db;
    private Uri imagemSelecionada;

    private boolean naoPerturbeAtual = false;

    private static final int PICK_IMAGE = 1;
    private static final int MAX_BIO = 200;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {

        View view = inflater.inflate(R.layout.fragment_editar_perfil, container, false);

        imagePerfil    = view.findViewById(R.id.imagePerfil);
        textNome       = view.findViewById(R.id.textNome);
        editBio        = view.findViewById(R.id.editBio);
        btnSalvar      = view.findViewById(R.id.btnSalvar);
        btnMudarStatus = view.findViewById(R.id.btnMudarStatus);

        auth = FirebaseAuth.getInstance();
        db   = FirebaseFirestore.getInstance();

        carregarDados();

        imagePerfil.setOnClickListener(v -> abrirGaleria());
        btnSalvar.setOnClickListener(v -> salvarPerfil());
        btnMudarStatus.setOnClickListener(v -> abrirDialogStatus());

        return view;
    }

    private void carregarDados() {

        String uid = auth.getCurrentUser().getUid();

        db.collection("usuarios").document(uid).get()
                .addOnSuccessListener(doc -> {

                    if (!doc.exists()) return;

                    textNome.setText(doc.getString("nome"));

                    String bio  = doc.getString("bio");
                    String foto = doc.getString("foto");

                    Boolean np = doc.getBoolean("naoPerturbe");
                    naoPerturbeAtual = np != null && np;
                    atualizarTextoBotaoStatus();

                    if (bio != null) editBio.setText(bio);

                    if (foto != null && !foto.isEmpty()) {
                        Bitmap bitmap = base64ToBitmap(foto);
                        if (bitmap != null) imagePerfil.setImageBitmap(bitmap);
                    }
                });
    }

    // ─── Status ───────────────────────────────────────────────────────────
    // Online/Offline agora são AUTOMÁTICOS (PresenceManager, via conexão
    // real com o Firebase Realtime Database). O único controle manual que
    // resta ao usuário é ativar/desativar o modo "Não perturbe", que tem
    // prioridade sobre o estado automático enquanto estiver ativo.

    private void atualizarTextoBotaoStatus() {
        btnMudarStatus.setText(naoPerturbeAtual
                ? "Desativar Não Perturbe"
                : "Ativar Não Perturbe");
    }

    private void abrirDialogStatus() {
        boolean novoValor = !naoPerturbeAtual;

        new AlertDialog.Builder(requireContext())
                .setTitle(novoValor ? "Ativar Não Perturbe" : "Desativar Não Perturbe")
                .setMessage(novoValor
                        ? "Enquanto ativado, seu status aparecerá como \"Não perturbe\" " +
                          "para outros jogadores, independente de você estar online ou não."
                        : "Seu status voltará a refletir automaticamente se você está " +
                          "online ou offline.")
                .setPositiveButton(novoValor ? "Ativar" : "Desativar", (d, w) -> {
                    naoPerturbeAtual = novoValor;
                    atualizarTextoBotaoStatus();

                    String uid = auth.getCurrentUser().getUid();
                    db.collection("usuarios").document(uid)
                            .update("naoPerturbe", naoPerturbeAtual)
                            .addOnSuccessListener(u ->
                                    Toast.makeText(getContext(),
                                            naoPerturbeAtual ? "Não perturbe ativado" : "Não perturbe desativado",
                                            Toast.LENGTH_SHORT).show());
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    // ─── Foto e bio ───────────────────────────────────────────────────────

    private void abrirGaleria() {
        Intent intent = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
        startActivityForResult(intent, PICK_IMAGE);
    }

    @Override
    public void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {

        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == PICK_IMAGE && resultCode == Activity.RESULT_OK && data != null) {
            imagemSelecionada = data.getData();
            imagePerfil.setImageURI(imagemSelecionada);
        }
    }

    private void salvarPerfil() {

        editBio.setError(null);

        String bio = editBio.getText().toString().trim();

        if (bio.length() > MAX_BIO) {
            editBio.setError("Bio muito longa (máximo " + MAX_BIO + " caracteres)");
            editBio.requestFocus();
            return;
        }

        String uid = auth.getCurrentUser().getUid();
        btnSalvar.setEnabled(false);

        if (imagemSelecionada == null) {
            // Só atualiza bio
            db.collection("usuarios").document(uid)
                    .update("bio", bio)
                    .addOnSuccessListener(u -> {
                        Toast.makeText(getContext(), "Perfil atualizado!", Toast.LENGTH_SHORT).show();
                        irParaPerfil();
                    })
                    .addOnFailureListener(e -> {
                        btnSalvar.setEnabled(true);
                        Toast.makeText(getContext(), "Erro ao salvar. Tente novamente", Toast.LENGTH_SHORT).show();
                    });
            return;
        }

        // Com foto nova
        String base64 = converterParaBase64(imagemSelecionada);

        if (base64 == null) {
            btnSalvar.setEnabled(true);
            Toast.makeText(getContext(), "Não foi possível processar a imagem. Tente outra", Toast.LENGTH_LONG).show();
            return;
        }

        db.collection("usuarios").document(uid)
                .update("bio", bio, "foto", base64)
                .addOnSuccessListener(u -> {
                    Toast.makeText(getContext(), "Perfil atualizado!", Toast.LENGTH_SHORT).show();
                    irParaPerfil();
                })
                .addOnFailureListener(e -> {
                    btnSalvar.setEnabled(true);
                    Toast.makeText(getContext(), "Erro ao salvar. Tente novamente", Toast.LENGTH_SHORT).show();
                });
    }

    private String converterParaBase64(Uri imageUri) {
        try {
            InputStream is = requireContext().getContentResolver().openInputStream(imageUri);
            Bitmap bitmap  = BitmapFactory.decodeStream(is);

            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            bitmap.compress(Bitmap.CompressFormat.JPEG, 60, baos);

            return Base64.encodeToString(baos.toByteArray(), Base64.DEFAULT);
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    private Bitmap base64ToBitmap(String base64) {
        try {
            byte[] bytes = Base64.decode(base64, Base64.DEFAULT);
            return BitmapFactory.decodeByteArray(bytes, 0, bytes.length);
        } catch (Exception e) {
            return null;
        }
    }

    private void irParaPerfil() {
        requireActivity().getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.nav_host, new MeuPerfilFragment())
                .commit();
    }
}
