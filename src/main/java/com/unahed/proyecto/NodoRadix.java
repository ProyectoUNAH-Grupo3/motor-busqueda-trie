package com.unahed.proyecto;

/**
 * Nodo del arbol radix (trie comprimido). A diferencia del trie, cada nodo
 * guarda un trozo de texto (la etiqueta de la arista que llega a el) y solo
 * tiene espacio para los hijos que realmente existen.
 */
class NodoRadix {
    static final NodoRadix[] SIN_HIJOS = new NodoRadix[0];

    String etiqueta;
    boolean esFin = false;
    int frecuencia = 0;
    int maxFrecuencia = 0;   // la mayor frecuencia entre las palabras de este nodo y de todo su subarbol (0 si no hay)
    NodoRadix[] hijos = SIN_HIJOS;   // ordenados por la primera letra de su etiqueta

    NodoRadix(String etiqueta) {
        this.etiqueta = etiqueta;
    }
}
