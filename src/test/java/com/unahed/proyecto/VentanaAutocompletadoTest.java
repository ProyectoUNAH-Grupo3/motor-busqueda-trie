package com.unahed.proyecto;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Pruebas unitarias de la parte de VentanaAutocompletado que no necesita pantalla (patron Arrange-Act-Assert). */
class VentanaAutocompletadoTest {

    @Test
    @DisplayName("ultimaPalabra devuelve lo que se esta escribiendo despues del ultimo espacio")
    void ultimaPalabra() {
        assertEquals("mun", VentanaAutocompletado.ultimaPalabra("hola mun"));
        assertEquals("c", VentanaAutocompletado.ultimaPalabra("una casa c"));
    }

    @Test
    @DisplayName("ultimaPalabra con una sola palabra devuelve esa palabra")
    void unaSolaPalabra() {
        assertEquals("hola", VentanaAutocompletado.ultimaPalabra("hola"));
    }

    @Test
    @DisplayName("ultimaPalabra es vacia si el texto esta vacio o termina en espacio")
    void vacia() {
        assertEquals("", VentanaAutocompletado.ultimaPalabra(""));
        assertEquals("", VentanaAutocompletado.ultimaPalabra("hola "));
    }
}
