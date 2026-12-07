package com.example.idle.viewmodel;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.ViewModel;

import com.example.idle.dados.modelo.mensagem;
import com.example.idle.dados.repositorio.RepositorioChat;

import java.util.List;

public class ViewModelChat extends ViewModel {

    private RepositorioChat repositorio = new RepositorioChat();

    public LiveData<List<mensagem>> getMensagens(String chatId) {
        return repositorio.getMensagens(chatId);
    }

    public void enviarMensagem(String chatId, mensagem mensagem) {
        repositorio.enviarMensagem(chatId, mensagem);
    }
}