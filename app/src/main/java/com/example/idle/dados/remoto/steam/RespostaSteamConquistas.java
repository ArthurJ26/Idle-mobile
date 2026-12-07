package com.example.idle.dados.remoto.steam;

import java.util.List;

public class RespostaSteamConquistas {

    public PlayerStats playerstats;

    public static class PlayerStats {
        public String gameName;
        public List<Conquista> achievements;
    }

    public static class Conquista {
        public String apiname;
        public int    achieved;     // 1 = desbloqueada
        public long   unlocktime;   // Unix timestamp
        public String name;         // nome exibível (retornado com l=pt)
        public String description;
    }
}
