package com.unahed.proyecto;

import java.text.Normalizer;
import java.util.Locale;

public final class Alfabeto {
    public static final String LETRAS = "abcdefghijklmnopqrstuvwxyz\u00f1\u00e1\u00e9\u00ed\u00f3\u00fa\u00fc";
    public static final int TAMANO = LETRAS.length();
    private static final int[] POSICION = new int[256];
    static {
        for (int i = 0; i < POSICION.length; i++) {
            POSICION[i] = -1;
        }
        for (int i = 0; i < TAMANO; i++) {
            POSICION[LETRAS.charAt(i)] = i;
        }
    }
    private Alfabeto() {
    }
    public static int posicion(char c) {
        return c < POSICION.length ? POSICION[c] : -1;
    }
    public static char letra(int posicion) {
        return LETRAS.charAt(posicion);
    }
    public static boolean esValida(String texto) {
        for (int i = 0; i < texto.length(); i++) {
            if (posicion(texto.charAt(i)) < 0) {
                return false;
            }
        }
        return true;
    }
    public static String normalizar(String texto) {
        String compuesto = Normalizer.normalize(texto, Normalizer.Form.NFC);
        return compuesto.trim().toLowerCase(Locale.ROOT);
    }
}
