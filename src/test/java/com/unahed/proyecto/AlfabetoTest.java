package com.unahed.proyecto;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Pruebas unitarias de Alfabeto (patron Arrange-Act-Assert). */
class AlfabetoTest {

    @Test
    @DisplayName("El alfabeto tiene 33 simbolos")
    void tamano() {
        assertEquals(33, Alfabeto.TAMANO);
    }

    @Test
    @DisplayName("posicion: a es 0, z es 25, la enie 26 y la u con dieresis 32")
    void posiciones() {
        assertEquals(0, Alfabeto.posicion('a'));
        assertEquals(25, Alfabeto.posicion('z'));
        assertEquals(26, Alfabeto.posicion('ñ'));
        assertEquals(32, Alfabeto.posicion('ü'));
    }

    @Test
    @DisplayName("posicion devuelve -1 para mayusculas, numeros, espacios, signos y otros idiomas")
    void posicionInvalida() {
        for (char c : new char[] {'A', 'Z', '1', ' ', '-', '.', 'ç', 'Ā', '中'}) {
            assertEquals(-1, Alfabeto.posicion(c), "caracter " + (int) c);
        }
    }

    @Test
    @DisplayName("letra es la operacion inversa de posicion")
    void letraEsInversa() {
        for (int i = 0; i < Alfabeto.TAMANO; i++) {
            assertEquals(i, Alfabeto.posicion(Alfabeto.letra(i)));
        }
    }

    @Test
    @DisplayName("esValida acepta letras del alfabeto y el texto vacio")
    void esValida() {
        assertTrue(Alfabeto.esValida("pingüino"));
        assertTrue(Alfabeto.esValida("año"));
        assertTrue(Alfabeto.esValida(""));
    }

    @Test
    @DisplayName("esValida rechaza espacios, numeros, mayusculas y signos")
    void noEsValida() {
        assertFalse(Alfabeto.esValida("dos palabras"));
        assertFalse(Alfabeto.esValida("abc1"));
        assertFalse(Alfabeto.esValida("Casa"));
        assertFalse(Alfabeto.esValida("ca-sa"));
    }

    @Test
    @DisplayName("normalizar quita espacios de los extremos y pasa a minusculas")
    void normalizarBasico() {
        assertEquals("casa", Alfabeto.normalizar("  CaSa  "));
        assertEquals("ñandú", Alfabeto.normalizar("ÑANDÚ"));
    }

    @Test
    @DisplayName("normalizar une la letra y su tilde en un solo caracter")
    void normalizarTilde() {
        String descompuesta = "camión";   // o + tilde combinada

        assertEquals("camión", Alfabeto.normalizar(descompuesta));
        assertTrue(Alfabeto.esValida(Alfabeto.normalizar(descompuesta)));
    }
}
