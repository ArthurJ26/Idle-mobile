package com.example.idle.dados.remoto.igdb;

import org.json.JSONObject;

import okhttp3.*;

import java.io.IOException;

public class TokenManager {

    public static String token = "";

    public static void gerarToken(String clientId, String clientSecret) {

        OkHttpClient client = new OkHttpClient();

        RequestBody body = new FormBody.Builder()
                .add("client_id", clientId)
                .add("client_secret", clientSecret)
                .add("grant_type", "client_credentials")
                .build();

        Request request = new Request.Builder()
                .url("https://id.twitch.tv/oauth2/token")
                .post(body)
                .build();

        client.newCall(request).enqueue(new Callback() {
            @Override
            public void onFailure(Call call, IOException e) {
                e.printStackTrace();
            }

            @Override
            public void onResponse(Call call, Response response) throws IOException {

                try {
                    String res = response.body().string();
                    JSONObject json = new JSONObject(res);
                    token = json.getString("access_token");
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }
        });
    }
}