package com.unahed.proyecto;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.StringReader;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Pruebas unitarias de Diccionario (patron Arrange-Act-Assert). */
class DiccionarioTest {

    private static Diccionario desde(String texto) throws IOException {
        return Diccionario.leer(new StringReader(texto));
    }

    @Test
    @DisplayName("leer toma una palabra y su frecuencia por linea")
    void leerBasico() throws IOException {
        Diccionario d = desde("de 100\nque 90\n");

        assertEquals(2, d.tamano());
        assertEquals("de", d.palabra(0));
        assertEquals(100, d.frecuencia(0));
        assertEquals("que", d.palabra(1));
        assertEquals(90, d.frecuencia(1));
    }

    @Test
    @DisplayName("leer ignora lineas vacias, comentarios, palabras o frecuencias no validas")
    void leerIgnoraLineasMalas() throws IOException {
        Diccionario d = desde("\n# comentario\nsolopalabra\nbuen dia 5\nabc1 5\ncasa abc\ncasa 0\ncasa -4\ngato 7\n");

        assertEquals(1, d.tamano());
        assertEquals("gato", d.palabra(0));
    }

    @Test
    @DisplayName("leer pasa a minusculas y acepta la enie y las tildes")
    void leerNormaliza() throws IOException {
        Diccionario d = desde("NIÑO 10\ncamión 5\n");

        assertEquals("niño", d.palabra(0));
        assertEquals("camión", d.palabra(1));
    }

    @Test
    @DisplayName("leer acepta tabulador, coma y punto y coma como separador")
    void leerSeparadores() throws IOException {
        Diccionario d = desde("uno\t10\ndos,20\ntres;30\ncuatro 40\n");

        assertEquals(4, d.tamano());
        assertEquals(20, d.frecuencia(1));
        assertEquals("tres", d.palabra(2));
    }

    @Test
    @DisplayName("leer ignora la marca de inicio (BOM) que agregan algunos editores de Windows")
    void leerConBom() throws IOException {
        Diccionario d = desde("\uFEFFcasa 20\ncama 10\n");

        assertEquals(2, d.tamano());
        assertEquals("casa", d.palabra(0));
    }

    @Test
    @DisplayName("leer un texto vacio da un diccionario vacio")
    void leerVacio() throws IOException {
        assertEquals(0, desde("").tamano());
    }

    @Test
    @DisplayName("leer crece mas alla de la capacidad inicial")
    void leerMuchasPalabras() throws IOException {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 3000; i++) {
            sb.append("a").append(Alfabeto.letra(i % 26)).append(Alfabeto.letra((i / 26) % 26)).append(" 5\n");
        }

        assertEquals(3000, desde(sb.toString()).tamano());
    }

    @Test
    @DisplayName("Un indice fuera de rango lanza IndexOutOfBoundsException")
    void indiceFueraDeRango() throws IOException {
        Diccionario d = desde("de 100\n");

        assertThrows(IndexOutOfBoundsException.class, () -> d.palabra(1));
        assertThrows(IndexOutOfBoundsException.class, () -> d.palabra(-1));
        assertThrows(IndexOutOfBoundsException.class, () -> d.frecuencia(1));
    }

    @Test
    @DisplayName("cargarEn inserta todas las palabras en el trie con su frecuencia")
    void cargarEnTrie() throws IOException {
        Diccionario d = desde("de 100\nque 90\ncasa 5\n");
        Trie trie = new Trie();

        d.cargarEn(trie);

        assertEquals(3, trie.totalPalabras());
        assertEquals(90, trie.frecuencia("que"));
    }

    @Test
    @DisplayName("cargarEn con limite inserta solo las primeras palabras")
    void cargarEnConLimite() throws IOException {
        Diccionario d = desde("de 100\nque 90\ncasa 5\n");
        Trie trie = new Trie();

        d.cargarEn(trie, 2);

        assertEquals(2, trie.totalPalabras());
        assertEquals(0, trie.frecuencia("casa"));
    }

    @Test
    @DisplayName("El diccionario incluido tiene 100 000 palabras validas, ordenadas de la mas a la menos frecuente")
    void recursoIncluido() throws IOException {
        Diccionario d = Diccionario.cargarRecurso();

        assertEquals(100_000, d.tamano());
        assertEquals("de", d.palabra(0));
        for (int i = 0; i < d.tamano(); i++) {
            assertTrue(Alfabeto.esValida(d.palabra(i)), d.palabra(i));
            assertTrue(d.frecuencia(i) >= 1);
            if (i > 0) {
                assertTrue(d.frecuencia(i - 1) >= d.frecuencia(i), "orden en la posicion " + i);
            }
        }
    }

    @Test
    @DisplayName("El diccionario incluido tiene palabras con enie y con tilde")
    void recursoConEspanol() throws IOException {
        Trie trie = new Trie();

        Diccionario.cargarRecurso().cargarEn(trie);

        assertTrue(trie.buscar("niño"));
        assertTrue(trie.buscar("camión"));
        assertTrue(trie.buscar("pingüino"));
    }
}
