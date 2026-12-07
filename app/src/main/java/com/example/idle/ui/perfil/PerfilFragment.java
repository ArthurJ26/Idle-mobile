package com.example.idle.ui.perfil;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.*;
import android.widget.*;

import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.example.idle.R;
import com.example.idle.dados.modelo.usuario;
import com.example.idle.viewmodel.ViewModelPerfil;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

public class PerfilFragment extends Fragment {

    private EditText editNome, editBio;
    private Button btnSalvar;

    private ViewModelPerfil viewModel;
    private String usuarioId;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {

        View view = inflater.inflate(R.layout.fragment_perfil, container, false);

        editNome = view.findViewById(R.id.editNome);
        editBio = view.findViewById(R.id.editBio);
        btnSalvar = view.findViewById(R.id.btnSalvar);

        viewModel = new ViewModelProvider(this).get(ViewModelPerfil.class);

        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();

        if (user != null) {
            usuarioId = user.getUid();
            carregarPerfil();
        }

        btnSalvar.setOnClickListener(v -> salvarPerfil());

        return view;
    }

    private void carregarPerfil() {

        viewModel.getUsuario(usuarioId).observe(getViewLifecycleOwner(), usuario -> {

            if (usuario != null) {
                editNome.setText(usuario.nome);
                editBio.setText(usuario.bio);
            }
        });
    }

    private void salvarPerfil() {

        String nome = editNome.getText().toString().trim();
        String bio = editBio.getText().toString().trim();

        if (TextUtils.isEmpty(nome)) {
            Toast.makeText(getContext(), "Nome obrigatório", Toast.LENGTH_SHORT).show();
            return;
        }

        usuario usuario = new usuario();
        usuario.uid = usuarioId;
        usuario.nome = nome;
        usuario.bio = bio;

        viewModel.salvarUsuario(usuario);

        Toast.makeText(getContext(), "Perfil atualizado", Toast.LENGTH_SHORT).show();
    }
}