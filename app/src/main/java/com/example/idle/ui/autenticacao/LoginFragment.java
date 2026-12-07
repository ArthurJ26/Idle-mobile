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
import com.example.idle.R;

public class LoginFragment extends Fragment {

    private TextInputEditText editEmail, editSenha;
    private Button btnLogin;
    private FirebaseAuth auth;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {

        View view = inflater.inflate(R.layout.fragment_login, container, false);

        editEmail = view.findViewById(R.id.editEmail);
        editSenha = view.findViewById(R.id.editSenha);
        btnLogin  = view.findViewById(R.id.btnLogin);

        view.findViewById(R.id.btnLogin).setOnClickListener(v -> fazerLogin());
        view.findViewById(R.id.textCriarConta).setOnClickListener(v -> abrirCadastro());

        auth = FirebaseAuth.getInstance();
                if (getActivity() instanceof MainActivity)
            ((MainActivity) getActivity()).setNavVisible(false);
        return view;
    }

    private void fazerLogin() {

        editEmail.setError(null);
        editSenha.setError(null);

        String email = editEmail.getText().toString().trim();
        String senha = editSenha.getText().toString().trim();

        boolean valido = true;

        if (email.isEmpty()) {
            editEmail.setError("Informe o e-mail");
            editEmail.requestFocus();
            valido = false;
        } else if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            editEmail.setError("E-mail inválido");
            editEmail.requestFocus();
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
        }

        if (!valido) return;

        btnLogin.setEnabled(false);

        auth.signInWithEmailAndPassword(email, senha)
                .addOnSuccessListener(result -> {
                    String uid = result.getUser().getUid();

                    // Conta suspensa/banida pelo painel admin não entra no app
                    com.google.firebase.firestore.FirebaseFirestore.getInstance()
                            .collection("usuarios").document(uid).get()
                            .addOnCompleteListener(task -> {
                                if (!isAdded()) return;
                                btnLogin.setEnabled(true);
                                String bloqueio = task.isSuccessful()
                                        ? com.example.idle.utils.ContaStatus.motivoBloqueio(task.getResult())
                                        : null;
                                if (bloqueio != null) {
                                    auth.signOut();
                                    new android.app.AlertDialog.Builder(requireContext())
                                            .setTitle("Acesso bloqueado")
                                            .setMessage(bloqueio)
                                            .setPositiveButton("OK", null).show();
                                    return;
                                }
                                entrarNoApp(uid);
                            });
                })
                .addOnFailureListener(e -> {
                    btnLogin.setEnabled(true);
                    mostrarErroFirebase(e);
                });
    }

    private void entrarNoApp(String uid) {
        if (getActivity() instanceof MainActivity) {
            MainActivity activity = (MainActivity) getActivity();
            activity.carregarDadosHeader(uid); // atualiza para a conta que acabou de logar
            activity.setNavVisible(true);
            activity.escutarNotificacoesNaoLidas(uid); // badge do sino da conta logada
            com.example.idle.utils.PresenceManager.iniciar(uid);
            com.example.idle.utils.AcessoLogger.registrar(activity, uid);
        }

        requireActivity().getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.nav_host, new com.example.idle.ui.principal.TelaPrincipalFragment())
                .commit();
    }

    private void mostrarErroFirebase(Exception e) {

        String codigo = "";
        if (e instanceof FirebaseAuthException) {
            codigo = ((FirebaseAuthException) e).getErrorCode();
        }

        switch (codigo) {
            case "ERROR_INVALID_EMAIL":
                editEmail.setError("E-mail inválido");
                editEmail.requestFocus();
                break;
            case "ERROR_USER_NOT_FOUND":
                editEmail.setError("Nenhuma conta com este e-mail");
                editEmail.requestFocus();
                break;
            case "ERROR_WRONG_PASSWORD":
            case "ERROR_INVALID_CREDENTIAL":
                editSenha.setError("E-mail ou senha incorretos");
                editSenha.requestFocus();
                break;
            case "ERROR_USER_DISABLED":
                Toast.makeText(getContext(), "Esta conta foi desativada", Toast.LENGTH_LONG).show();
                break;
            case "ERROR_TOO_MANY_REQUESTS":
                Toast.makeText(getContext(), "Muitas tentativas. Tente novamente mais tarde", Toast.LENGTH_LONG).show();
                break;
            case "ERROR_NETWORK_REQUEST_FAILED":
                Toast.makeText(getContext(), "Sem conexão com a internet", Toast.LENGTH_LONG).show();
                break;
            default:
                Toast.makeText(getContext(), "Erro ao fazer login. Verifique seus dados", Toast.LENGTH_SHORT).show();
                break;
        }
    }

    private void abrirCadastro() {
        requireActivity().getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.nav_host, new CadastroFragment())
                .addToBackStack(null)
                .commit();
    }
}
