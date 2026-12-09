package com.unahed.proyecto;

import java.util.Arrays;
final class TopK {
    private final String[] palabras;
    private final long[] puntajes;
    private int cantidad = 0;

    TopK(int capacidad) {
        if (capacidad < 1) {
            throw new IllegalArgumentException("La capacidad debe ser 1 o mayor.");
        }
        palabras = new String[capacidad];
        puntajes = new long[capacidad];
    }
    boolean admite(long puntaje) {
        return cantidad < palabras.length || puntaje > puntajes[cantidad - 1];
    }

    void ofrecer(String palabra, long puntaje) {
        if (!admite(puntaje)) {
            return;
        }
        int pos = (cantidad < palabras.length) ? cantidad++ : cantidad - 1;
        while (pos > 0 && puntajes[pos - 1] < puntaje) {
            palabras[pos] = palabras[pos - 1];
            puntajes[pos] = puntajes[pos - 1];
            pos--;
        }
        palabras[pos] = palabra;
        puntajes[pos] = puntaje;
    }
    String[] palabras() {
        return Arrays.copyOf(palabras, cantidad);
    }
}
