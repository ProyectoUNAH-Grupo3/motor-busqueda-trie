package com.unahed.proyecto;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Pruebas unitarias de la distancia de edicion que usa Benchmark como referencia (patron Arrange-Act-Assert). */
class BenchmarkTest {

    @Test
    @DisplayName("Dos palabras iguales estan a distancia 0")
    void iguales() {
        assertTrue(Benchmark.distanciaMenorOIgual("casa", "casa", 0));
    }

    @Test
    @DisplayName("Una letra cambiada, de mas o de menos es distancia 1")
    void distanciaUno() {
        assertTrue(Benchmark.distanciaMenorOIgual("casa", "cosa", 1));
        assertTrue(Benchmark.distanciaMenorOIgual("casa", "casas", 1));
        assertTrue(Benchmark.distanciaMenorOIgual("casa", "csa", 1));
        assertFalse(Benchmark.distanciaMenorOIgual("casa", "cosa", 0));
    }

    @Test
    @DisplayName("Dos cambios son distancia 2 y tres cambios superan el limite 2")
    void distanciaDos() {
        assertTrue(Benchmark.distanciaMenorOIgual("casa", "cuso", 2));
        assertFalse(Benchmark.distanciaMenorOIgual("casa", "cuto", 2));
    }

    @Test
    @DisplayName("Si el largo difiere en mas que el limite, se descarta")
    void largosMuyDistintos() {
        assertFalse(Benchmark.distanciaMenorOIgual("a", "abcd", 2));
    }

    @Test
    @DisplayName("Comparar con una palabra vacia")
    void conVacia() {
        assertTrue(Benchmark.distanciaMenorOIgual("", "ab", 2));
        assertFalse(Benchmark.distanciaMenorOIgual("", "abc", 2));
    }

    @Test
    @DisplayName("Se miden los tamanos que caben en el diccionario y, si hace falta, el diccionario completo")
    void tamanos() {
        assertArrayEquals(new int[] {5}, Benchmark.tamanosPara(5));
        assertArrayEquals(new int[] {1000}, Benchmark.tamanosPara(1000));
        assertArrayEquals(new int[] {1000, 5000}, Benchmark.tamanosPara(5000));
        assertArrayEquals(new int[] {1000, 10_000, 100_000}, Benchmark.tamanosPara(100_000));
        assertArrayEquals(new int[] {1000, 10_000, 100_000, 250_000}, Benchmark.tamanosPara(250_000));
    }

    @Test
    @DisplayName("ejecutar imprime las cuatro tablas con un diccionario pequeno")
    void ejecutarConDiccionarioPequeno() throws IOException {
        StringBuilder texto = new StringBuilder();
        for (int i = 0; i < 300; i++) {
            texto.append(Alfabeto.letra(i % 26)).append(Alfabeto.letra((i / 26) % 26)).append(Alfabeto.letra((i / 7) % 26))
                    .append("a ").append(1 + i).append('\n');
        }
        Diccionario d = Diccionario.leer(new StringReader(texto.toString()));
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();

        try (PrintStream salida = new PrintStream(buffer, true, StandardCharsets.UTF_8)) {
            Benchmark.ejecutar(d, salida);
        }

        String resultado = buffer.toString(StandardCharsets.UTF_8);
        for (String titulo : new String[] {"## Construccion", "## Autocompletado", "## Correccion", "## Memoria"}) {
            assertTrue(resultado.contains(titulo), titulo);
        }
    }

    @Test
    @DisplayName("ejecutar con un diccionario vacio lanza IllegalArgumentException")
    void ejecutarVacio() throws IOException {
        Diccionario vacio = Diccionario.leer(new StringReader(""));

        assertThrows(IllegalArgumentException.class, () -> Benchmark.ejecutar(vacio, System.out));
    }
}
