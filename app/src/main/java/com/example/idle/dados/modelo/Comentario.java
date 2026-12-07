package com.example.idle.dados.modelo;
import java.util.List;

public class Comentario {
    public String id;
    public String userId;
    public String nomeUsuario;
    public String fotoUsuario;
    public String texto;
    public long   timestamp;
    public int    curtidas;
    public List<String> usuariosCurtiram;
    public Comentario() {}
}
