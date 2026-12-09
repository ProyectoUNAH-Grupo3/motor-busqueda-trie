package com.unahed.proyecto;

public class MotorBusqueda {

    public static final int DISTANCIA_MAXIMA = 2;

    public enum Tipo { VACIO, AUTOCOMPLETADO, CORRECCION, SIN_RESULTADOS }
    public record Resultado(Tipo tipo, String[] palabras) {
    }

    private final Trie trie;
    public MotorBusqueda() {
        this(new Trie());
    }
    public MotorBusqueda(Trie trie) {
        this.trie = trie;
    }

    public Trie trie() {
        return trie;
    }
    public String[] autocompletar(String texto, int k) {
        String prefijo = Alfabeto.normalizar(texto);
        if (prefijo.isEmpty()) {
            return new String[0];
        }
        return trie.sugerir(prefijo, k);
    }
    public String[] corregir(String texto, int k) {
        String palabra = Alfabeto.normalizar(texto);
        if (palabra.isEmpty()) {
            return new String[0];
        }
        return trie.corregir(palabra, DISTANCIA_MAXIMA, k);
    }
    public static int distanciaEdicion(String a, String b) {
        int[] anterior = new int[b.length() + 1];
        int[] actual = new int[b.length() + 1];
        for (int j = 0; j <= b.length(); j++) {
            anterior[j] = j;
        }
        for (int i = 1; i <= a.length(); i++) {
            actual[0] = i;
            for (int j = 1; j <= b.length(); j++) {
                int cambiar = anterior[j - 1] + (a.charAt(i - 1) == b.charAt(j - 1) ? 0 : 1);
                actual[j] = Math.min(Math.min(actual[j - 1] + 1, anterior[j] + 1), cambiar);
            }
            int[] tmp = anterior;
            anterior = actual;
            actual = tmp;
        }
        return anterior[b.length()];
    }
    public Resultado consultar(String texto, int k) {
        if (Alfabeto.normalizar(texto).isEmpty()) {
            return new Resultado(Tipo.VACIO, new String[0]);
        }
        String[] sugerencias = autocompletar(texto, k);
        if (sugerencias.length > 0) {
            return new Resultado(Tipo.AUTOCOMPLETADO, sugerencias);
        }
        String[] correcciones = corregir(texto, k);
        if (correcciones.length > 0) {
            return new Resultado(Tipo.CORRECCION, correcciones);
        }
        return new Resultado(Tipo.SIN_RESULTADOS, new String[0]);
    }
}
