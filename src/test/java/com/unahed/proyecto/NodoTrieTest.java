package com.unahed.proyecto;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Pruebas unitarias de NodoTrie (patron Arrange-Act-Assert). */
class NodoTrieTest {

    @Test
    @DisplayName("Un nodo nuevo tiene un hijo vacio por cada simbolo del alfabeto, no es fin de palabra y no tiene frecuencia")
    void nodoNuevo() {
        NodoTrie nodo = new NodoTrie();

        assertEquals(Alfabeto.TAMANO, nodo.hijos.length);
        for (NodoTrie hijo : nodo.hijos) {
            assertNull(hijo);
        }
        assertFalse(nodo.esFin);
        assertEquals(0, nodo.frecuencia);
    }
}
