package com.example.idle.viewmodel;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.ViewModel;

import com.example.idle.dados.modelo.usuario;
import com.example.idle.dados.repositorio.RepositorioPerfil;

public class ViewModelPerfil extends ViewModel {

    private RepositorioPerfil repositorio = new RepositorioPerfil();

    public LiveData<usuario> getUsuario(String uid) {
        return repositorio.getUsuario(uid);
    }

    public void salvarUsuario(usuario usuario) {
        repositorio.salvarUsuario(usuario);
    }
}