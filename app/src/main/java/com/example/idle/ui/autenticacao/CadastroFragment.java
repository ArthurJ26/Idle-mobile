package com.example.idle.ui.autenticacao;

import com.example.idle.MainActivity;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.Toast;

import androidx.fragment.app.Fragment;

import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthException;
import com.google.firebase.firestore.FirebaseFirestore;
import com.example.idle.R;

import java.util.HashMap;
import java.util.Map;

public class CadastroFragment extends Fragment {

    private TextInputEditText editNome, editEmail, editSenha, editConfirmarSenha;
    private Button btnCadastrar;
    private FirebaseAuth auth;
    private FirebaseFirestore db;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {

        View view = inflater.inflate(R.layout.fragment_cadastro, container, false);

        editNome          = view.findViewById(R.id.editNome);
        editEmail         = view.findViewById(R.id.editEmail);
        editSenha         = view.findViewById(R.id.editSenha);
        editConfirmarSenha = view.findViewById(R.id.editConfirmarSenha);
        btnCadastrar      = view.findViewById(R.id.btnCadastrar);

        view.findViewById(R.id.btnCadastrar).setOnClickListener(v -> cadastrar());

        auth = FirebaseAuth.getInstance();
        db   = FirebaseFirestore.getInstance();
                if (getActivity() instanceof MainActivity)
            ((MainActivity) getActivity()).setNavVisible(false);
        return view;
    }

    private void cadastrar() {

        editNome.setError(null);
        editEmail.setError(null);
        editSenha.setError(null);
        if (editConfirmarSenha != null) editConfirmarSenha.setError(null);

        String nome   = editNome.getText().toString().trim();
        String email  = editEmail.getText().toString().trim();
        String senha  = editSenha.getText().toString().trim();
        String conf   = editConfirmarSenha != null
                ? editConfirmarSenha.getText().toString().trim()
                : senha;

        boolean valido = true;

        if (nome.isEmpty()) {
            editNome.setError("Informe seu nome");
            editNome.requestFocus();
            valido = false;
        } else if (nome.length() < 2) {
            editNome.setError("Nome muito curto (mínimo 2 caracteres)");
            editNome.requestFocus();
            valido = false;
        } else if (nome.length() > 30) {
            editNome.setError("Nome muito longo (máximo 30 caracteres)");
            editNome.requestFocus();
            valido = false;
        }

        if (email.isEmpty()) {
            editEmail.setError("Informe o e-mail");
            if (valido) editEmail.requestFocus();
            valido = false;
        } else if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            editEmail.setError("E-mail inválido");
            if (valido) editEmail.requestFocus();
            valido = false;
        }

        if (senha.isEmpty()) {
            editSenha.setError("Informe a senha");
            if (valido) editSenha.requestFocus();
            valido = false;
        } else if (senha.length() < 6) {
            editSenha.setError("A senha deve ter pelo menos 6 caracteres");
            if (valido) editSenha.requestFocus();
            valido = false;
        } else if (!senha.equals(conf) && editConfirmarSenha != null) {
            editConfirmarSenha.setError("As senhas não coincidem");
            if (valido) editConfirmarSenha.requestFocus();
            valido = false;
        }

        if (!valido) return;

        btnCadastrar.setEnabled(false);

        auth.createUserWithEmailAndPassword(email, senha)
                .addOnSuccessListener(result -> {

                    String uid = result.getUser().getUid();

                    Map<String, Object> usuario = new HashMap<>();
                    usuario.put("uid", uid);
                    usuario.put("nome", nome);
                    usuario.put("email", email);
                    usuario.put("bio", "");
                    usuario.put("foto", "");
                    usuario.put("procurandoEquipe", false);
                    usuario.put("criadoEm", System.currentTimeMillis()); // usado pelo painel admin (novos cadastros)

                    db.collection("usuarios").document(uid).set(usuario);

                    Toast.makeText(getContext(), "Conta criada com sucesso! Faça login.", Toast.LENGTH_LONG).show();
                    auth.signOut(); // evita sessão pendurada da conta recém-criada
                    voltarLogin();
                })
                .addOnFailureListener(e -> {
                    btnCadastrar.setEnabled(true);
                    mostrarErroFirebase(e);
                });
    }

    private void mostrarErroFirebase(Exception e) {

        String codigo = "";
        if (e instanceof FirebaseAuthException) {
            codigo = ((FirebaseAuthException) e).getErrorCode();
        }

        switch (codigo) {
            case "ERROR_EMAIL_ALREADY_IN_USE":
                editEmail.setError("Este e-mail já está cadastrado");
                editEmail.requestFocus();
                break;
            case "ERROR_INVALID_EMAIL":
                editEmail.setError("E-mail inválido");
                editEmail.requestFocus();
                break;
            case "ERROR_WEAK_PASSWORD":
                editSenha.setError("Senha muito fraca — use pelo menos 6 caracteres");
                editSenha.requestFocus();
                break;
            case "ERROR_NETWORK_REQUEST_FAILED":
                Toast.makeText(getContext(), "Sem conexão com a internet", Toast.LENGTH_LONG).show();
                break;
            default:
                Toast.makeText(getContext(), "Erro ao criar conta. Tente novamente", Toast.LENGTH_SHORT).show();
                break;
        }
    }

    private void voltarLogin() {
        requireActivity().getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.nav_host, new LoginFragment())
                .commit();
    }
}
