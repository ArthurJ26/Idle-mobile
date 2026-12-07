package com.example.idle.dados.modelo;

public class Promocao {

    public String title;
    public String salePrice;
    public String normalPrice;
    public String thumb;
    public String dealID;

    public String storeID;

    public String getNomeLoja() {

        if (storeID == null) return "Loja desconhecida";

        switch (storeID) {
            case "1": return "Steam";
            case "2": return "GamersGate";
            case "3": return "GreenManGaming";
            case "7": return "GOG";
            case "8": return "EA";
            case "11": return "Humble Store";
            case "13": return "Ubisoft Store";
            case "15": return "Fanatical";
            case "25": return "Epic Games";

            default: return "Outra loja";
        }
    }
}