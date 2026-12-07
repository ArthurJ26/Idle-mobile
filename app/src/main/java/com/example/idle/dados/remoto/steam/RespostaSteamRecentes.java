package com.example.idle.dados.remoto.steam;

import java.util.List;

public class RespostaSteamRecentes {

    public Response response;

    public static class Response {
        public int total_count;
        public List<JogoRecente> games;
    }

    public static class JogoRecente {
        public int    appid;
        public String name;
        public int    playtime_forever;   // minutos no total
        public int    playtime_2weeks;    // minutos nas últimas 2 semanas
        public String img_icon_url;       // hash do ícone (usar com Steam CDN)
    }
}
