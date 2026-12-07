package com.example.idle.dados.repositorio;

import androidx.lifecycle.MutableLiveData;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

public class RepositorioAutenticacao {

    private FirebaseAuth auth = FirebaseAuth.getInstance();

    // LOGIN
    public MutableLiveData<FirebaseUser> login(String email, String senha) {

        MutableLiveData<FirebaseUser> resultado = new MutableLiveData<>();

        auth.signInWithEmailAndPassword(email, senha)
                .addOnSuccessListener(authResult ->
                        resultado.setValue(authResult.getUser())
                )
                .addOnFailureListener(e ->
                        resultado.setValue(null)
                );

        return resultado;
    }

    // CADASTRO
    public MutableLiveData<FirebaseUser> cadastrar(String email, String senha) {

        MutableLiveData<FirebaseUser> resultado = new MutableLiveData<>();

        auth.createUserWithEmailAndPassword(email, senha)
                .addOnSuccessListener(authResult ->
                        resultado.setValue(authResult.getUser())
                )
                .addOnFailureListener(e ->
                        resultado.setValue(null)
                );

        return resultado;
    }

    // USUÁRIO LOGADO
    public FirebaseUser getUsuarioAtual() {
        return auth.getCurrentUser();
    }
}