package com.example.idle.dados.modelo;

public class usuario {

    public String  uid;
    public String  nome;
    public String  email;
    public String  bio;
    public String  avatarUrl;
    public boolean procurandoEquipe;
    public String  jogoQueEstouBuscando;
    public String  modoProcurando;
    public String  status;       // legado — não usar mais para online/offline
    public boolean naoPerturbe;  // flag manual — true = modo Não perturbe ativo

    public usuario() {}

    public usuario(String uid, String nome, String email) {
        this.uid                  = uid;
        this.nome                 = nome;
        this.email                = email;
        this.bio                  = "";
        this.avatarUrl            = "";
        this.procurandoEquipe     = false;
        this.jogoQueEstouBuscando = "";
        this.modoProcurando       = "";
        this.naoPerturbe           = false;
    }
}
