package com.unahed.proyecto;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Pruebas unitarias de TopK (patron Arrange-Act-Assert). */
class TopKTest {

    @Test
    @DisplayName("Una capacidad menor que 1 lanza IllegalArgumentException")
    void capacidadInvalida() {
        assertThrows(IllegalArgumentException.class, () -> new TopK(0));
        assertThrows(IllegalArgumentException.class, () -> new TopK(-2));
    }

    @Test
    @DisplayName("Sin ofrecer nada, no hay palabras")
    void vacio() {
        assertEquals(0, new TopK(3).palabras().length);
    }

    @Test
    @DisplayName("Guarda las palabras de mayor a menor puntaje")
    void ordena() {
        TopK top = new TopK(5);
        top.ofrecer("b", 20);
        top.ofrecer("a", 10);
        top.ofrecer("c", 30);

        assertArrayEquals(new String[] {"c", "b", "a"}, top.palabras());
    }

    @Test
    @DisplayName("Cuando esta llena descarta la peor")
    void descartaLaPeor() {
        TopK top = new TopK(2);
        top.ofrecer("a", 10);
        top.ofrecer("b", 20);
        top.ofrecer("c", 15);

        assertArrayEquals(new String[] {"b", "c"}, top.palabras());
    }

    @Test
    @DisplayName("Una palabra peor que todas no entra cuando esta llena")
    void noEntraLaPeor() {
        TopK top = new TopK(2);
        top.ofrecer("a", 10);
        top.ofrecer("b", 20);

        assertFalse(top.admite(5));
        top.ofrecer("c", 5);

        assertArrayEquals(new String[] {"b", "a"}, top.palabras());
    }

    @Test
    @DisplayName("En un empate se queda la que llego primero")
    void empate() {
        TopK top = new TopK(2);
        top.ofrecer("a", 10);
        top.ofrecer("b", 10);
        top.ofrecer("c", 10);

        assertFalse(top.admite(10));
        assertArrayEquals(new String[] {"a", "b"}, top.palabras());
    }

    @Test
    @DisplayName("Mientras hay espacio admite cualquier puntaje")
    void admiteConEspacio() {
        TopK top = new TopK(3);
        top.ofrecer("a", 100);

        assertTrue(top.admite(1));
    }
}
