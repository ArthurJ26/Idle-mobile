package com.example.idle.dados.modelo;
import java.util.List;

public class Equipe {
    public String id;
    public String nomeEquipe;
    public String jogoNome;
    public String jogoCapa;
    public String modo;
    public int    maxJogadores;
    public String liderId;
    public List<String> membros;
    public boolean fechada;   // true quando time está completo
    public Equipe() {}
}
