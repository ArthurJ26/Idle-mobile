package com.example.idle.dados.modelo;

import java.util.List;

public class JogoIGDB {

    public int    id;
    public String name;
    public Cover  cover;
    public double rating;

    public List<ExternalGame> external_games;

    public static class Cover {
        public String url;
    }

    public static class ExternalGame {
        public String uid;      // Steam appid como string
        public int    category; // 1 = Steam
    }

    /** Retorna o Steam appid se o jogo estiver no Steam, null caso contrário */
    public String getSteamAppId() {
        if (external_games == null) return null;
        for (ExternalGame eg : external_games)
            if (eg.category == 1 && eg.uid != null && !eg.uid.isEmpty())
                return eg.uid;
        return null;
    }

    /**
     * URL da capa para exibição:
     *  - Steam 600×900 se o jogo tiver Steam appid
     *  - IGDB cover_big como fallback
     */
    public String getCapaUrl() {
        String sid = getSteamAppId();
        if (sid != null)
            return "https://cdn.akamai.steamstatic.com/steam/apps/" + sid + "/library_600x900.jpg";
        // Fallback IGDB: t_cover_big_2x (528×748 — proporção retrato similar à Steam)
        if (cover != null && cover.url != null)
            return "https:" + cover.url
                    .replace("t_thumb", "t_cover_big_2x")
                    .replace("t_cover_small", "t_cover_big_2x");
        return null;
    }
}
