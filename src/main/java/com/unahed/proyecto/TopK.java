package com.unahed.proyecto;

import java.util.Arrays;

/**
 * Guarda las k mejores palabras que se le ofrecen, de mayor a menor puntaje.
 * Es un arreglo ordenado de tamano k: cada palabra nueva se coloca por
 * insercion y la peor se descarta. En un empate se queda la que llego primero.
 * No usa PriorityQueue ni ninguna otra coleccion de la biblioteca estandar.
 */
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

    /** Verdadero si una palabra con ese puntaje entraria en la lista. */
    boolean admite(long puntaje) {
        return cantidad < palabras.length || puntaje > puntajes[cantidad - 1];
    }

    void ofrecer(String palabra, long puntaje) {
        if (!admite(puntaje)) {
            return;
        }
        // Si hay espacio se usa un lugar nuevo; si no, se reemplaza la ultima (la peor).
        int pos = (cantidad < palabras.length) ? cantidad++ : cantidad - 1;
        while (pos > 0 && puntajes[pos - 1] < puntaje) {
            palabras[pos] = palabras[pos - 1];
            puntajes[pos] = puntajes[pos - 1];
            pos--;
        }
        palabras[pos] = palabra;
        puntajes[pos] = puntaje;
    }

    /** Las palabras guardadas, de mejor a peor. */
    String[] palabras() {
        return Arrays.copyOf(palabras, cantidad);
    }
}
