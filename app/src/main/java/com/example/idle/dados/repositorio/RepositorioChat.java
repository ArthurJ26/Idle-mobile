package com.example.idle.dados.repositorio;

import androidx.lifecycle.MutableLiveData;

import com.google.firebase.firestore.*;

import com.example.idle.dados.modelo.mensagem;

import java.util.ArrayList;
import java.util.List;

public class RepositorioChat {

    private FirebaseFirestore db = FirebaseFirestore.getInstance();

    // ENVIAR MENSAGEM
    public void enviarMensagem(String chatId, mensagem mensagem) {

        db.collection("chats")
                .document(chatId)
                .collection("mensagens")
                .add(mensagem);
    }

    // OUVIR MENSAGENS (TEMPO REAL)
    public MutableLiveData<List<mensagem>> getMensagens(String chatId) {

        MutableLiveData<List<mensagem>> resultado = new MutableLiveData<>();

        db.collection("chats")
                .document(chatId)
                .collection("mensagens")
                .orderBy("timestamp")
                .addSnapshotListener((value, error) -> {

                    if (error != null) return;

                    List<mensagem> lista = new ArrayList<>();

                    if (value != null) {
                        for (DocumentSnapshot doc : value.getDocuments()) {
                            mensagem m = doc.toObject(mensagem.class);
                            lista.add(m);
                        }
                    }

                    resultado.setValue(lista);
                });

        return resultado;
    }
}