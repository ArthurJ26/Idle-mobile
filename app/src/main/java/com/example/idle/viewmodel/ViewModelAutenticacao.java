package com.example.idle.viewmodel;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.ViewModel;

import com.google.firebase.auth.FirebaseUser;
import com.example.idle.dados.repositorio.RepositorioAutenticacao;

public class ViewModelAutenticacao extends ViewModel {

    private RepositorioAutenticacao repositorio = new RepositorioAutenticacao();

    public LiveData<FirebaseUser> login(String email, String senha) {
        return repositorio.login(email, senha);
    }

    public LiveData<FirebaseUser> cadastrar(String email, String senha) {
        return repositorio.cadastrar(email, senha);
    }

    public FirebaseUser getUsuarioAtual() {
        return repositorio.getUsuarioAtual();
    }
}