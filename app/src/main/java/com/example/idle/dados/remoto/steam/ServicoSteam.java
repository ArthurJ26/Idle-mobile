package com.example.idle.dados.remoto.steam;

import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.Query;

public interface ServicoSteam {

    /** Jogos do usuário (ordenados por playtime) */
    @GET("IPlayerService/GetOwnedGames/v1/")
    Call<RespostaSteam> getJogosUsuario(
            @Query("key") String apiKey,
            @Query("steamid") String steamId,
            @Query("include_appinfo") boolean includeInfo
    );

    /** Jogos jogados recentemente */
    @GET("IPlayerService/GetRecentlyPlayedGames/v1/")
    Call<RespostaSteamRecentes> getJogosRecentes(
            @Query("key") String apiKey,
            @Query("steamid") String steamId,
            @Query("count") int count
    );

    /** Conquistas de um jogo específico */
    @GET("ISteamUserStats/GetPlayerAchievements/v1/")
    Call<RespostaSteamConquistas> getConquistas(
            @Query("key") String apiKey,
            @Query("steamid") String steamId,
            @Query("appid") int appid,
            @Query("l") String language
    );
}
