package com.unahed.proyecto;

import java.text.Normalizer;
import java.util.Locale;

/**
 * Alfabeto del trie: las 26 letras a-z, la enie y las vocales con tilde
 * (a, e, i, o, u) mas la u con dieresis. Son 33 simbolos.
 *
 * Cada simbolo tiene una posicion de 0 a 32. Esa posicion es el indice del
 * hijo dentro del arreglo de un nodo del trie.
 */
public final class Alfabeto {

    public static final String LETRAS = "abcdefghijklmnopqrstuvwxyz\u00f1\u00e1\u00e9\u00ed\u00f3\u00fa\u00fc";
    public static final int TAMANO = LETRAS.length();

    // Tabla de busqueda: codigo del caracter -> posicion en LETRAS (o -1).
    // Todos los simbolos del alfabeto tienen codigo menor que 256.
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

    /** Posicion del caracter en el alfabeto, o -1 si no pertenece a el. */
    public static int posicion(char c) {
        return c < POSICION.length ? POSICION[c] : -1;
    }

    /** Caracter que corresponde a una posicion (0 a TAMANO - 1). */
    public static char letra(int posicion) {
        return LETRAS.charAt(posicion);
    }

    /** Verdadero si todos los caracteres del texto pertenecen al alfabeto (el texto vacio es valido). */
    public static boolean esValida(String texto) {
        for (int i = 0; i < texto.length(); i++) {
            if (posicion(texto.charAt(i)) < 0) {
                return false;
            }
        }
        return true;
    }

    /** Quita espacios de los extremos, pasa a minusculas y unifica las tildes en una sola letra. */
    public static String normalizar(String texto) {
        String compuesto = Normalizer.normalize(texto, Normalizer.Form.NFC);
        return compuesto.trim().toLowerCase(Locale.ROOT);
    }
}
