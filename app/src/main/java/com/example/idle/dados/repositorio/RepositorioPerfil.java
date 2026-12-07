package com.example.idle.dados.repositorio;

import androidx.lifecycle.MutableLiveData;

import com.google.firebase.firestore.FirebaseFirestore;
import com.example.idle.dados.modelo.usuario;

public class RepositorioPerfil {

    private FirebaseFirestore db = FirebaseFirestore.getInstance();

    // SALVAR PERFIL
    public void salvarUsuario(usuario usuario) {
        db.collection("usuarios")
                .document(usuario.uid)
                .set(usuario);
    }

    // BUSCAR PERFIL
    public MutableLiveData<usuario> getUsuario(String uid) {

        MutableLiveData<usuario> resultado = new MutableLiveData<>();

        db.collection("usuarios")
                .document(uid)
                .addSnapshotListener((documento, erro) -> {

                    if (erro != null) return;

                    if (documento != null && documento.exists()) {
                        usuario usuario = documento.toObject(usuario.class);
                        resultado.setValue(usuario);
                    }
                });

        return resultado;
    }
}