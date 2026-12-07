package com.example.idle.utils;

public class ConversorMoeda {

    private static double taxa = 5.0; // fallback inicial

    public static void setTaxa(double novaTaxa) {
        taxa = novaTaxa;
    }

    public static String paraReal(String valorDolar) {

        try {
            double dolar = Double.parseDouble(valorDolar);
            double real = dolar * taxa;

            return String.format("R$ %.2f", real);

        } catch (Exception e) {
            return "R$ --";
        }
    }
}