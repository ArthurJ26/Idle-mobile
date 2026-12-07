package com.example.idle.viewmodel;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.ViewModel;

import com.example.idle.dados.modelo.JogoApi;
import com.example.idle.dados.modelo.JogoIGDB;
import com.example.idle.dados.remoto.steam.RespostaSteam;
import com.example.idle.dados.repositorio.RepositorioJogos;

import java.util.List;

public class ViewModelJogos extends ViewModel {

    private RepositorioJogos repositorio = new RepositorioJogos();

    // 🔍 Jogos da RAWG
    public LiveData<List<JogoIGDB>> buscarJogos(String termo) {
        return repositorio.buscarJogos(termo);
    }

    // 🎮 Biblioteca Steam
    public LiveData<List<RespostaSteam.JogoSteam>> getJogosSteam() {
        return repositorio.getJogosSteam();
    }
}