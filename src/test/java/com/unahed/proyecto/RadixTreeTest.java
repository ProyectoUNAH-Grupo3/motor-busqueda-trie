package com.unahed.proyecto;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Pruebas unitarias de RadixTree (patron Arrange-Act-Assert). */
class RadixTreeTest {

    private RadixTree radix;

    @BeforeEach
    void preparar() {
        radix = new RadixTree();
    }

    @Test
    @DisplayName("Una palabra insertada se encuentra")
    void insertarYBuscar() {
        radix.insertar("casa");

        assertTrue(radix.buscar("casa"));
        assertEquals(1, radix.totalPalabras());
    }

    @Test
    @DisplayName("En un arbol vacio no se encuentra nada y solo existe la raiz")
    void vacio() {
        assertFalse(radix.buscar("casa"));
        assertEquals(0, radix.totalPalabras());
        assertEquals(1, radix.totalNodos());
    }

    @Test
    @DisplayName("Dos palabras con prefijo comun dividen la arista")
    void dividirArista() {
        radix.insertar("casa");
        radix.insertar("cama");

        assertTrue(radix.buscar("casa"));
        assertTrue(radix.buscar("cama"));
        assertFalse(radix.buscar("ca"));    // "ca" es solo un tramo del camino
        assertEquals(4, radix.totalNodos());   // raiz, "ca", "sa", "ma"
    }

    @Test
    @DisplayName("Una palabra que es prefijo de otra se encuentra, en cualquier orden de insercion")
    void palabraPrefijoDeOtra() {
        radix.insertar("casa");
        radix.insertar("ca");

        RadixTree alReves = new RadixTree();
        alReves.insertar("ca");
        alReves.insertar("casa");

        for (RadixTree r : new RadixTree[] {radix, alReves}) {
            assertTrue(r.buscar("ca"));
            assertTrue(r.buscar("casa"));
            assertFalse(r.buscar("cas"));
            assertEquals(3, r.totalNodos());   // raiz, "ca", "sa"
            assertEquals(2, r.totalPalabras());
        }
    }

    @Test
    @DisplayName("Una palabra mas larga que el camino existente no cuenta como encontrada")
    void buscarMasLarga() {
        radix.insertar("casa");

        assertFalse(radix.buscar("casas"));
        assertFalse(radix.buscar("cas"));
        assertFalse(radix.buscar("x"));
    }

    @Test
    @DisplayName("Insertar sin frecuencia usa 1 y repetir no cambia nada")
    void duplicado() {
        radix.insertar("casa");
        radix.insertar("casa");

        assertEquals(1, radix.frecuencia("casa"));
        assertEquals(1, radix.totalPalabras());
    }

    @Test
    @DisplayName("Insertar con frecuencia la guarda y reemplaza la anterior")
    void frecuencia() {
        radix.insertar("casa", 7);
        radix.insertar("casa", 12);

        assertEquals(12, radix.frecuencia("casa"));
        assertEquals(0, radix.frecuencia("cas"));
        assertEquals(0, radix.frecuencia("otra"));
    }

    @Test
    @DisplayName("La frecuencia se conserva cuando una arista se divide")
    void frecuenciaTrasDividir() {
        radix.insertar("casa", 7);
        radix.insertar("cama", 9);
        radix.insertar("ca", 3);

        assertEquals(7, radix.frecuencia("casa"));
        assertEquals(9, radix.frecuencia("cama"));
        assertEquals(3, radix.frecuencia("ca"));
    }

    @Test
    @DisplayName("sugerir ordena por frecuencia y limita a k")
    void sugerir() {
        radix.insertar("casa", 10);
        radix.insertar("cama", 30);
        radix.insertar("casco", 20);
        radix.insertar("perro", 99);

        assertArrayEquals(new String[] {"cama", "casco", "casa"}, radix.sugerir("ca", 10));
        assertArrayEquals(new String[] {"cama", "casco"}, radix.sugerir("ca", 2));
    }

    @Test
    @DisplayName("sugerir con un prefijo que termina a la mitad de una arista")
    void sugerirMitadDeArista() {
        radix.insertar("estructura", 5);

        assertArrayEquals(new String[] {"estructura"}, radix.sugerir("estr", 3));
        assertArrayEquals(new String[] {"estructura"}, radix.sugerir("estructur", 3));
        assertArrayEquals(new String[] {"estructura"}, radix.sugerir("estructura", 3));
    }

    @Test
    @DisplayName("sugerir sin coincidencias, con prefijo distinto a mitad de arista o con el arbol vacio devuelve un arreglo vacio")
    void sugerirSinResultados() {
        assertEquals(0, radix.sugerir("a", 3).length);   // arbol vacio

        radix.insertar("estructura");

        assertEquals(0, radix.sugerir("x", 3).length);
        assertEquals(0, radix.sugerir("estrato", 3).length);    // se separa a mitad de la arista
        assertEquals(0, radix.sugerir("estructuras", 3).length);   // mas largo que la palabra
    }

    @Test
    @DisplayName("El prefijo vacio devuelve las k palabras mas frecuentes")
    void sugerirPrefijoVacio() {
        radix.insertar("de", 100);
        radix.insertar("que", 90);
        radix.insertar("casa", 5);

        assertArrayEquals(new String[] {"de", "que"}, radix.sugerir("", 2));
    }

    @Test
    @DisplayName("sugerir con k menor que 1 lanza IllegalArgumentException")
    void kInvalido() {
        assertThrows(IllegalArgumentException.class, () -> radix.sugerir("a", 0));
    }

    @Test
    @DisplayName("Insertar una palabra vacia, con caracteres no validos o con frecuencia menor que 1 lanza IllegalArgumentException")
    void insertarInvalida() {
        assertThrows(IllegalArgumentException.class, () -> radix.insertar(""));
        assertThrows(IllegalArgumentException.class, () -> radix.insertar("Casa"));
        assertThrows(IllegalArgumentException.class, () -> radix.insertar("ca sa"));
        assertThrows(IllegalArgumentException.class, () -> radix.insertar("casa", 0));
        assertEquals(0, radix.totalPalabras());
    }

    @Test
    @DisplayName("Un argumento null lanza NullPointerException")
    void argumentoNull() {
        assertThrows(NullPointerException.class, () -> radix.insertar(null));
        assertThrows(NullPointerException.class, () -> radix.insertar(null, 3));
        assertThrows(NullPointerException.class, () -> radix.buscar(null));
        assertThrows(NullPointerException.class, () -> radix.frecuencia(null));
        assertThrows(NullPointerException.class, () -> radix.sugerir(null, 3));
        radix.insertar("casa");
        assertThrows(NullPointerException.class, () -> radix.sugerir(null, 3));
    }

    @Test
    @DisplayName("Funciona con la enie y las tildes")
    void alfabetoEspanol() {
        radix.insertar("niño", 10);
        radix.insertar("niña", 20);
        radix.insertar("nido", 5);

        assertTrue(radix.buscar("niño"));
        assertFalse(radix.buscar("nino"));
        assertArrayEquals(new String[] {"niña", "niño"}, radix.sugerir("niñ", 5));
    }

    @Test
    @DisplayName("Con las mismas palabras tiene menos nodos que el trie")
    void menosNodosQueElTrie() {
        Trie trie = new Trie();
        for (String p : new String[] {"casa", "casas", "casita", "casco", "cama", "camino", "caminar"}) {
            trie.insertar(p);
            radix.insertar(p);
        }

        assertTrue(radix.totalNodos() < trie.totalNodos());
        assertEquals(trie.totalPalabras(), radix.totalPalabras());
    }

    @Test
    @DisplayName("Da exactamente las mismas sugerencias que el trie en 500 palabras al azar (con empates)")
    void igualQueElTrie() {
        Random azar = new Random(3);
        Trie trie = new Trie();
        List<String> palabras = new ArrayList<>(palabrasAlAzar(azar, 500));
        for (String p : palabras) {
            int frecuencia = 1 + azar.nextInt(20);   // pocas frecuencias distintas: muchos empates
            trie.insertar(p, frecuencia);
            radix.insertar(p, frecuencia);
        }
        for (int intento = 0; intento < 300; intento++) {
            String base = palabras.get(azar.nextInt(palabras.size()));
            String prefijo = base.substring(0, azar.nextInt(base.length() + 1));
            int k = 1 + azar.nextInt(10);

            assertArrayEquals(trie.sugerir(prefijo, k), radix.sugerir(prefijo, k), "prefijo '" + prefijo + "' k=" + k);
        }
        for (String p : palabras) {
            assertTrue(radix.buscar(p));
            assertEquals(trie.frecuencia(p), radix.frecuencia(p));
        }
    }

    @Test
    @DisplayName("Cambiar la frecuencia de una palabra (subirla o bajarla) se refleja en sugerir")
    void sugerirTrasCambiarFrecuencia() {
        radix.insertar("casa", 50);
        radix.insertar("cama", 30);
        radix.insertar("casco", 40);

        radix.insertar("casa", 10);   // baja
        assertArrayEquals(new String[] {"casco", "cama", "casa"}, radix.sugerir("ca", 5));

        radix.insertar("casa", 90);   // sube
        assertArrayEquals(new String[] {"casa", "casco", "cama"}, radix.sugerir("ca", 5));
    }

    @Test
    @DisplayName("La mayor frecuencia guardada se actualiza al insertar, dividir aristas y reemplazar")
    void maxFrecuenciaSeMantiene() {
        assertEquals(0, radix.maxFrecuencia());

        radix.insertar("casa", 50);
        assertEquals(50, radix.maxFrecuencia());

        radix.insertar("cama", 30);   // divide la arista "casa"
        assertEquals(50, radix.maxFrecuencia());

        radix.insertar("casa", 10);
        assertEquals(30, radix.maxFrecuencia());

        radix.insertar("ca", 80);
        assertEquals(80, radix.maxFrecuencia());
    }

    @Test
    @DisplayName("La poda respeta el desempate: con la misma frecuencia gana la que va antes en el alfabeto")
    void podaRespetaElDesempate() {
        radix.insertar("zeta", 7);
        radix.insertar("beta", 7);
        radix.insertar("alfa", 7);
        radix.insertar("gama", 7);

        assertArrayEquals(new String[] {"alfa", "beta"}, radix.sugerir("", 2));
    }

    @Test
    @DisplayName("Da lo mismo que el trie aunque se repitan palabras con otras frecuencias (con empates)")
    void igualQueElTrieConCambiosDeFrecuencia() {
        Random azar = new Random(8);
        Trie trie = new Trie();
        List<String> palabras = new ArrayList<>(palabrasAlAzar(azar, 120));
        for (int paso = 0; paso < 1200; paso++) {
            String palabra = palabras.get(azar.nextInt(palabras.size()));
            int frecuencia = 1 + azar.nextInt(5);
            trie.insertar(palabra, frecuencia);
            radix.insertar(palabra, frecuencia);
            if (paso % 4 == 0) {
                String base = palabras.get(azar.nextInt(palabras.size()));
                String prefijo = base.substring(0, azar.nextInt(base.length() + 1));
                int k = 1 + azar.nextInt(6);

                assertArrayEquals(trie.sugerir(prefijo, k), radix.sugerir(prefijo, k), "paso " + paso + ", prefijo '" + prefijo + "'");
            }
        }
    }

    private static Set<String> palabrasAlAzar(Random azar, int cantidad) {
        String letras = "abcdnñ";
        Set<String> unicas = new LinkedHashSet<>();
        while (unicas.size() < cantidad) {
            StringBuilder sb = new StringBuilder();
            int largo = 1 + azar.nextInt(7);
            for (int i = 0; i < largo; i++) {
                sb.append(letras.charAt(azar.nextInt(letras.length())));
            }
            unicas.add(sb.toString());
        }
        return unicas;
    }
}
