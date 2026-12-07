package com.example.idle.dados.remoto.steam;

import java.util.List;

public class RespostaSteam {

    public Response response;

    public static class Response {
        public List<JogoSteam> games;
    }

    public static class JogoSteam {
        public int appid;
        public String name;
        public int playtime_forever;
    }
}