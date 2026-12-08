package com.unahed.proyecto;

/**
 * Nodo del trie: un caracter dentro de un camino.
 *
 * @author Acxel Fabricio Canales Caceres, 20241000716
 *         (ampliado para el alfabeto espanol y la frecuencia de uso)
 */
public class NodoTrie {
    NodoTrie[] hijos = new NodoTrie[Alfabeto.TAMANO];
    boolean esFin = false;
    int frecuencia = 0;   // solo tiene sentido cuando esFin es verdadero
    int maxFrecuencia = 0;   // la mayor frecuencia entre las palabras de este nodo y de todo su subarbol (0 si no hay)
}
