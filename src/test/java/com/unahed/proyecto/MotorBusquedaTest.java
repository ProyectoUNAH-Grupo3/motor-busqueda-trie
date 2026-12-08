package com.unahed.proyecto;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.util.Arrays;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Pruebas unitarias de MotorBusqueda (patron Arrange-Act-Assert). */
class MotorBusquedaTest {

    private MotorBusqueda motor;

    @BeforeEach
    void preparar() {
        motor = new MotorBusqueda();
        motor.trie().insertar("casa", 50);
        motor.trie().insertar("cama", 30);
        motor.trie().insertar("casco", 20);
        motor.trie().insertar("perro", 90);
    }

    @Test
    @DisplayName("El motor trabaja sobre el trie que recibe")
    void usaElTrieDado() {
        Trie trie = new Trie();

        assertSame(trie, new MotorBusqueda(trie).trie());
    }

    @Test
    @DisplayName("autocompletar devuelve las mas frecuentes con ese prefijo")
    void autocompletar() {
        assertArrayEquals(new String[] {"casa", "cama"}, motor.autocompletar("ca", 2));
    }

    @Test
    @DisplayName("autocompletar normaliza mayusculas y espacios")
    void autocompletarNormaliza() {
        assertArrayEquals(new String[] {"casa", "casco"}, motor.autocompletar("  CAS ", 5));
    }

    @Test
    @DisplayName("autocompletar con texto vacio devuelve un arreglo vacio")
    void autocompletarVacio() {
        assertEquals(0, motor.autocompletar("", 5).length);
        assertEquals(0, motor.autocompletar("   ", 5).length);
    }

    @Test
    @DisplayName("corregir devuelve palabras a distancia 2 o menos, la mas cercana primero")
    void corregir() {
        // "cesa": casa esta a distancia 1, cama a 2, casco a 3 (queda fuera)
        assertArrayEquals(new String[] {"casa", "cama"}, motor.corregir("cesa", 3));
    }

    @Test
    @DisplayName("corregir con texto vacio devuelve un arreglo vacio")
    void corregirVacio() {
        assertEquals(0, motor.corregir("", 5).length);
    }

    @Test
    @DisplayName("corregir no devuelve palabras a mas de 2 de distancia")
    void corregirLejos() {
        assertEquals(0, motor.corregir("xyzwv", 5).length);
    }

    @Test
    @DisplayName("consultar con texto vacio responde VACIO")
    void consultarVacio() {
        assertEquals(MotorBusqueda.Tipo.VACIO, motor.consultar("", 5).tipo());
    }

    @Test
    @DisplayName("consultar autocompleta cuando hay palabras que empiezan igual")
    void consultarAutocompleta() {
        MotorBusqueda.Resultado r = motor.consultar("ca", 5);

        assertEquals(MotorBusqueda.Tipo.AUTOCOMPLETADO, r.tipo());
        assertArrayEquals(new String[] {"casa", "cama", "casco"}, r.palabras());
    }

    @Test
    @DisplayName("consultar corrige cuando nada empieza igual")
    void consultarCorrige() {
        MotorBusqueda.Resultado r = motor.consultar("pero", 5);   // nada empieza con "pero"... salvo que se corrija

        assertEquals(MotorBusqueda.Tipo.CORRECCION, r.tipo());
        assertEquals("perro", r.palabras()[0]);
    }

    @Test
    @DisplayName("consultar responde SIN_RESULTADOS cuando no hay nada cerca")
    void consultarSinResultados() {
        MotorBusqueda.Resultado r = motor.consultar("xyzwv", 5);

        assertEquals(MotorBusqueda.Tipo.SIN_RESULTADOS, r.tipo());
        assertEquals(0, r.palabras().length);
    }

    @Test
    @DisplayName("distanciaEdicion cuenta letras cambiadas, de mas y de menos")
    void distanciaEdicion() {
        assertEquals(0, MotorBusqueda.distanciaEdicion("casa", "casa"));
        assertEquals(1, MotorBusqueda.distanciaEdicion("casa", "cosa"));
        assertEquals(1, MotorBusqueda.distanciaEdicion("casa", "casas"));
        assertEquals(1, MotorBusqueda.distanciaEdicion("casa", "csa"));
        assertEquals(2, MotorBusqueda.distanciaEdicion("casa", "cuso"));
        assertEquals(4, MotorBusqueda.distanciaEdicion("", "casa"));
        assertEquals(4, MotorBusqueda.distanciaEdicion("casa", ""));
        assertEquals(1, MotorBusqueda.distanciaEdicion("pinguino", "ping\u00fcino"));
    }

    @Test
    @DisplayName("Un argumento null lanza NullPointerException")
    void argumentoNull() {
        assertThrows(NullPointerException.class, () -> motor.autocompletar(null, 3));
        assertThrows(NullPointerException.class, () -> motor.corregir(null, 3));
        assertThrows(NullPointerException.class, () -> motor.consultar(null, 3));
    }

    @Test
    @DisplayName("Con el diccionario en espanol, una palabra mal escrita se corrige a la que tiene dieresis")
    void diccionarioCorrigeDieresis() throws IOException {
        MotorBusqueda real = new MotorBusqueda();
        Diccionario.cargarRecurso().cargarEn(real.trie());

        MotorBusqueda.Resultado r = real.consultar("pingino", 5);   // nada empieza asi

        assertEquals(MotorBusqueda.Tipo.CORRECCION, r.tipo());
        assertEquals("ping\u00fcino", r.palabras()[0]);
    }

    @Test
    @DisplayName("Con el diccionario en espanol, un prefijo se autocompleta")
    void diccionarioAutocompleta() throws IOException {
        MotorBusqueda real = new MotorBusqueda();
        Diccionario.cargarRecurso().cargarEn(real.trie());

        String[] sugerencias = real.autocompletar("estructur", 5);

        assertEquals(5, sugerencias.length);
        assertTrue(Arrays.asList(sugerencias).contains("estructura"), Arrays.toString(sugerencias));
    }
}
