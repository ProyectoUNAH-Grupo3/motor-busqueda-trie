package com.unahed.proyecto;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Pruebas unitarias de Trie (patron Arrange-Act-Assert). */
class TrieTest {

    private static final String SIN_PALABRAS = "No hay palabras con ese prefijo.";

    private Trie trie;

    @BeforeEach
    void preparar() {
        trie = new Trie();
    }

    private void insertar(String... palabras) {
        for (String p : palabras) {
            trie.insertar(p);
        }
    }

    private List<String> listar(String prefijo) {
        return SalidaCapturada.lineas(() -> trie.listarPorPrefijo(prefijo));
    }

    // ---------- insertar y buscar ----------

    @Test
    @DisplayName("Una palabra insertada se encuentra")
    void insertarYBuscar() {
        trie.insertar("casa");

        assertTrue(trie.buscar("casa"));
    }

    @Test
    @DisplayName("En un trie vacio no se encuentra nada")
    void buscarEnTrieVacio() {
        assertFalse(trie.buscar("casa"));
    }

    @Test
    @DisplayName("Un prefijo o una palabra mas larga no cuentan como existentes")
    void buscarDistingueDePrefijo() {
        insertar("camino");

        assertFalse(trie.buscar("cami"));
        assertFalse(trie.buscar("caminos"));
    }

    @Test
    @DisplayName("Funciona con los extremos del alfabeto: a y z")
    void extremosDelAlfabeto() {
        insertar("a", "z", "az");

        assertTrue(trie.buscar("a"));
        assertTrue(trie.buscar("z"));
        assertTrue(trie.buscar("az"));
        assertFalse(trie.buscar("za"));
    }

    @Test
    @DisplayName("Admite una palabra muy larga")
    void palabraLarga() {
        String larga = "ab".repeat(500);

        trie.insertar(larga);

        assertTrue(trie.buscar(larga));
    }

    @Test
    @DisplayName("Insertar repetida no duplica: una eliminacion la quita")
    void insertarRepetida() {
        insertar("sol", "sol");

        assertEquals(List.of("sol"), listar("sol"));
        assertTrue(trie.eliminar("sol"));
        assertFalse(trie.buscar("sol"));
    }

    // ---------- eliminar ----------

    @Test
    @DisplayName("Eliminar la unica palabra deja el trie sin ramas")
    void eliminarUnica() {
        insertar("sol");

        assertTrue(trie.eliminar("sol"));

        assertFalse(trie.buscar("sol"));
        assertEquals(List.of(SIN_PALABRAS), listar("s"));
    }

    @Test
    @DisplayName("Eliminar una palabra inexistente o un prefijo devuelve false")
    void eliminarInexistente() {
        insertar("sol");

        assertFalse(trie.eliminar("luna"));
        assertFalse(trie.eliminar("so"));
        assertTrue(trie.buscar("sol"));
    }

    @Test
    @DisplayName("Eliminar en un trie vacio devuelve false")
    void eliminarEnVacio() {
        assertFalse(trie.eliminar("sol"));
    }

    @Test
    @DisplayName("Eliminar un prefijo-palabra conserva la palabra larga")
    void eliminarCortaConservaLarga() {
        insertar("sol", "solar");

        assertTrue(trie.eliminar("sol"));

        assertFalse(trie.buscar("sol"));
        assertTrue(trie.buscar("solar"));
    }

    @Test
    @DisplayName("Eliminar la palabra larga conserva la corta y poda la rama")
    void eliminarLargaConservaCorta() {
        insertar("sol", "solar");

        assertTrue(trie.eliminar("solar"));

        assertTrue(trie.buscar("sol"));
        assertEquals(List.of(SIN_PALABRAS), listar("sola"));
    }

    @Test
    @DisplayName("Eliminar una palabra conserva las que comparten prefijo")
    void eliminarConservaHermanas() {
        insertar("casa", "casco");

        assertTrue(trie.eliminar("casa"));

        assertEquals(List.of("casco"), listar("cas"));
    }

    @Test
    @DisplayName("Una palabra eliminada se puede volver a insertar")
    void reinsertar() {
        insertar("sol");
        trie.eliminar("sol");

        trie.insertar("sol");

        assertTrue(trie.buscar("sol"));
    }

    // ---------- listarPorPrefijo ----------

    @Test
    @DisplayName("Lista en orden alfabetico solo las palabras del prefijo")
    void listarEnOrden() {
        insertar("casco", "perro", "casa", "cama");

        assertEquals(List.of("cama", "casa", "casco"), listar("ca"));
    }

    @Test
    @DisplayName("Incluye la palabra igual al prefijo")
    void listarIncluyeExacta() {
        insertar("solar", "sol");

        assertEquals(List.of("sol", "solar"), listar("sol"));
    }

    @Test
    @DisplayName("El prefijo vacio lista todas las palabras")
    void listarTodas() {
        insertar("b", "a");

        assertEquals(List.of("a", "b"), listar(""));
    }

    @Test
    @DisplayName("Avisa cuando no hay coincidencias")
    void listarSinCoincidencias() {
        insertar("casa");

        assertEquals(List.of(SIN_PALABRAS), listar("x"));
    }

    @Test
    @DisplayName("Avisa cuando el trie esta vacio")
    void listarTrieVacio() {
        assertEquals(List.of(SIN_PALABRAS), listar(""));
    }

    @Test
    @DisplayName("Listar no modifica el trie")
    void listarNoModifica() {
        insertar("casa");

        listar("ca");

        assertEquals(List.of("casa"), listar(""));
    }

    // ---------- frecuencia y alfabeto ----------

    @Test
    @DisplayName("Insertar con frecuencia la guarda")
    void insertarConFrecuencia() {
        trie.insertar("casa", 40);

        assertEquals(40, trie.frecuencia("casa"));
    }

    @Test
    @DisplayName("Insertar sin frecuencia usa 1 y repetir no la cambia")
    void insertarSinFrecuencia() {
        trie.insertar("casa");
        trie.insertar("casa");

        assertEquals(1, trie.frecuencia("casa"));
    }

    @Test
    @DisplayName("Insertar con frecuencia una palabra existente reemplaza la frecuencia")
    void insertarReemplazaFrecuencia() {
        trie.insertar("casa", 5);
        trie.insertar("casa", 9);

        assertEquals(9, trie.frecuencia("casa"));
        assertEquals(1, trie.totalPalabras());
    }

    @Test
    @DisplayName("La frecuencia de una palabra inexistente o de un prefijo es 0")
    void frecuenciaInexistente() {
        trie.insertar("camino", 7);

        assertEquals(0, trie.frecuencia("cami"));
        assertEquals(0, trie.frecuencia("x"));
        assertEquals(0, trie.frecuencia(""));
    }

    @Test
    @DisplayName("Una frecuencia menor que 1 lanza IllegalArgumentException y no inserta")
    void frecuenciaInvalida() {
        assertThrows(IllegalArgumentException.class, () -> trie.insertar("casa", 0));
        assertThrows(IllegalArgumentException.class, () -> trie.insertar("casa", -3));

        assertFalse(trie.buscar("casa"));
    }

    @Test
    @DisplayName("Insertar una palabra con caracteres fuera del alfabeto o vacia lanza IllegalArgumentException")
    void insertarInvalida() {
        for (String invalida : new String[] {"", "Casa", "ca sa", "ca-sa", "casa1", "caça"}) {
            assertThrows(IllegalArgumentException.class, () -> trie.insertar(invalida), invalida);
        }

        assertEquals(0, trie.totalPalabras());
        assertEquals(1, trie.totalNodos());   // no quedo ninguna rama a medias
    }

    @Test
    @DisplayName("Funciona con la enie, las tildes y la dieresis")
    void alfabetoEspanol() {
        insertar("niño", "camión", "pingüino", "árbol");

        assertTrue(trie.buscar("niño"));
        assertTrue(trie.buscar("camión"));
        assertTrue(trie.buscar("pingüino"));
        assertTrue(trie.buscar("árbol"));
        assertFalse(trie.buscar("nino"));
        assertFalse(trie.buscar("camion"));
    }

    @Test
    @DisplayName("Buscar o eliminar con un caracter fuera del alfabeto no encuentra nada")
    void consultarInvalida() {
        insertar("casa");

        assertFalse(trie.buscar("Casa"));
        assertFalse(trie.buscar("ca1"));
        assertFalse(trie.eliminar("CASA"));
        assertEquals(0, trie.frecuencia("c4sa"));
        assertTrue(trie.buscar("casa"));
    }

    @Test
    @DisplayName("totalPalabras cuenta sin repetidos y baja al eliminar")
    void totalPalabras() {
        assertEquals(0, trie.totalPalabras());

        insertar("a", "ab", "ab", "b");
        assertEquals(3, trie.totalPalabras());

        trie.eliminar("ab");
        trie.eliminar("ab");
        assertEquals(2, trie.totalPalabras());
    }

    @Test
    @DisplayName("totalNodos cuenta la raiz y vuelve a 1 al eliminar todo")
    void totalNodos() {
        assertEquals(1, trie.totalNodos());

        insertar("ab", "ac");
        assertEquals(4, trie.totalNodos());   // raiz, a, b, c

        trie.eliminar("ab");
        trie.eliminar("ac");
        assertEquals(1, trie.totalNodos());
    }

    @Test
    @DisplayName("Eliminar borra la frecuencia: al reinsertar vuelve a empezar en 1")
    void eliminarBorraFrecuencia() {
        trie.insertar("casa", 50);
        trie.eliminar("casa");

        trie.insertar("casa");

        assertEquals(1, trie.frecuencia("casa"));
    }

    // ---------- sugerir ----------

    @Test
    @DisplayName("sugerir ordena por frecuencia, de mayor a menor")
    void sugerirOrdenaPorFrecuencia() {
        trie.insertar("casa", 10);
        trie.insertar("cama", 30);
        trie.insertar("casco", 20);
        trie.insertar("perro", 99);

        assertArrayEquals(new String[] {"cama", "casco", "casa"}, trie.sugerir("ca", 10));
    }

    @Test
    @DisplayName("sugerir devuelve como maximo k palabras")
    void sugerirLimitaAK() {
        trie.insertar("casa", 10);
        trie.insertar("cama", 30);
        trie.insertar("casco", 20);

        assertArrayEquals(new String[] {"cama", "casco"}, trie.sugerir("ca", 2));
    }

    @Test
    @DisplayName("sugerir con k mayor que las coincidencias devuelve las que hay")
    void sugerirKGrande() {
        trie.insertar("casa", 10);

        assertArrayEquals(new String[] {"casa"}, trie.sugerir("ca", 1000));
        assertArrayEquals(new String[] {"casa"}, trie.sugerir("ca", Integer.MAX_VALUE));
    }

    @Test
    @DisplayName("sugerir incluye la palabra igual al prefijo")
    void sugerirIncluyeExacta() {
        trie.insertar("sol", 5);
        trie.insertar("solar", 3);

        assertArrayEquals(new String[] {"sol", "solar"}, trie.sugerir("sol", 5));
    }

    @Test
    @DisplayName("En un empate de frecuencia queda primero la que va antes en el alfabeto")
    void sugerirEmpate() {
        trie.insertar("b", 4);
        trie.insertar("a", 4);
        trie.insertar("c", 4);

        assertArrayEquals(new String[] {"a", "b", "c"}, trie.sugerir("", 3));
    }

    @Test
    @DisplayName("El prefijo vacio devuelve las k palabras mas frecuentes de todo el trie")
    void sugerirPrefijoVacio() {
        trie.insertar("de", 100);
        trie.insertar("que", 90);
        trie.insertar("casa", 5);

        assertArrayEquals(new String[] {"de", "que"}, trie.sugerir("", 2));
    }

    @Test
    @DisplayName("sugerir sin coincidencias, con prefijo invalido o en un trie vacio devuelve un arreglo vacio")
    void sugerirSinResultados() {
        assertEquals(0, trie.sugerir("ca", 3).length);   // trie vacio

        trie.insertar("casa");

        assertEquals(0, trie.sugerir("x", 3).length);
        assertEquals(0, trie.sugerir("CA", 3).length);
        assertEquals(0, trie.sugerir("ca1", 3).length);
    }

    @Test
    @DisplayName("sugerir con k menor que 1 lanza IllegalArgumentException")
    void sugerirKInvalido() {
        assertThrows(IllegalArgumentException.class, () -> trie.sugerir("a", 0));
        assertThrows(IllegalArgumentException.class, () -> trie.sugerir("a", -1));
    }

    @Test
    @DisplayName("sugerir no modifica el trie")
    void sugerirNoModifica() {
        trie.insertar("casa", 3);

        trie.sugerir("ca", 5);

        assertEquals(1, trie.totalPalabras());
        assertEquals(3, trie.frecuencia("casa"));
    }

    @Test
    @DisplayName("sugerir funciona con la enie y las tildes")
    void sugerirEspanol() {
        trie.insertar("niño", 20);
        trie.insertar("niña", 10);
        trie.insertar("nido", 30);

        assertArrayEquals(new String[] {"niño", "niña"}, trie.sugerir("niñ", 5));
    }

    @Test
    @DisplayName("sugerir coincide con una busqueda por fuerza bruta en 400 palabras al azar")
    void sugerirContraFuerzaBruta() {
        Random azar = new Random(1);
        List<String> palabras = palabrasAlAzar(azar, 400);
        // Frecuencias todas distintas, para que no haya empates
        for (int i = 0; i < palabras.size(); i++) {
            trie.insertar(palabras.get(i), i + 1);
        }
        for (int intento = 0; intento < 200; intento++) {
            String prefijo = palabras.get(azar.nextInt(palabras.size()));
            prefijo = prefijo.substring(0, azar.nextInt(prefijo.length() + 1));
            int k = 1 + azar.nextInt(8);

            List<String> esperado = new ArrayList<>();
            for (int i = palabras.size() - 1; i >= 0 && esperado.size() < k; i--) {   // mayor frecuencia primero
                if (palabras.get(i).startsWith(prefijo)) {
                    esperado.add(palabras.get(i));
                }
            }
            assertEquals(esperado, Arrays.asList(trie.sugerir(prefijo, k)), "prefijo '" + prefijo + "' k=" + k);
        }
    }

    // ---------- poda por frecuencia maxima (sugerir) ----------

    @Test
    @DisplayName("sugerir sigue bien despues de eliminar la palabra mas frecuente de una rama")
    void sugerirTrasEliminarLaMasFrecuente() {
        trie.insertar("casa", 50);
        trie.insertar("casco", 40);
        trie.insertar("cama", 30);
        trie.insertar("perro", 90);

        trie.eliminar("casa");

        assertArrayEquals(new String[] {"casco", "cama"}, trie.sugerir("ca", 5));
        assertArrayEquals(new String[] {"perro", "casco"}, trie.sugerir("", 2));
    }

    @Test
    @DisplayName("sugerir sigue bien despues de bajar la frecuencia de una palabra")
    void sugerirTrasBajarFrecuencia() {
        trie.insertar("casa", 50);
        trie.insertar("cama", 30);
        trie.insertar("casa", 10);   // reemplaza la frecuencia por una menor

        assertArrayEquals(new String[] {"cama", "casa"}, trie.sugerir("ca", 5));
        assertArrayEquals(new String[] {"cama"}, trie.sugerir("", 1));
    }

    @Test
    @DisplayName("sugerir sigue bien despues de subir la frecuencia de una palabra")
    void sugerirTrasSubirFrecuencia() {
        trie.insertar("casa", 5);
        trie.insertar("cama", 30);
        trie.insertar("casa", 80);

        assertArrayEquals(new String[] {"casa", "cama"}, trie.sugerir("ca", 5));
    }

    @Test
    @DisplayName("La poda respeta el desempate: con la misma frecuencia gana la que va antes en el alfabeto")
    void podaRespetaElDesempate() {
        trie.insertar("zeta", 7);
        trie.insertar("beta", 7);
        trie.insertar("alfa", 7);
        trie.insertar("gama", 7);

        assertArrayEquals(new String[] {"alfa", "beta"}, trie.sugerir("", 2));
        assertArrayEquals(new String[] {"alfa", "beta", "gama", "zeta"}, trie.sugerir("", 10));
    }

    @Test
    @DisplayName("La mayor frecuencia guardada sube y baja con insertar, reemplazar y eliminar (la poda depende de ella)")
    void maxFrecuenciaSeMantiene() {
        assertEquals(0, trie.maxFrecuencia());

        trie.insertar("casa", 50);
        trie.insertar("cama", 30);
        assertEquals(50, trie.maxFrecuencia());

        trie.insertar("casa", 10);
        assertEquals(30, trie.maxFrecuencia());

        trie.insertar("cama", 70);
        assertEquals(70, trie.maxFrecuencia());

        trie.eliminar("cama");
        assertEquals(10, trie.maxFrecuencia());

        trie.eliminar("casa");
        assertEquals(0, trie.maxFrecuencia());
    }

    @Test
    @DisplayName("sugerir coincide con la fuerza bruta tras muchas inserciones, cambios de frecuencia y eliminaciones (con empates)")
    void sugerirContraFuerzaBrutaConCambios() {
        Random azar = new Random(11);
        List<String> palabras = palabrasAlAzar(azar, 150);
        java.util.Map<String, Integer> modelo = new java.util.HashMap<>();
        for (int paso = 0; paso < 1500; paso++) {
            String palabra = palabras.get(azar.nextInt(palabras.size()));
            if (azar.nextInt(4) == 0) {
                trie.eliminar(palabra);
                modelo.remove(palabra);
            } else {
                int frecuencia = 1 + azar.nextInt(6);   // pocas frecuencias: muchos empates
                trie.insertar(palabra, frecuencia);
                modelo.put(palabra, frecuencia);
            }
            if (paso % 5 == 0) {
                String base = palabras.get(azar.nextInt(palabras.size()));
                String prefijo = base.substring(0, azar.nextInt(base.length() + 1));
                int k = 1 + azar.nextInt(6);

                assertEquals(esperadoSugerir(modelo, prefijo, k), Arrays.asList(trie.sugerir(prefijo, k)),
                        "paso " + paso + ", prefijo '" + prefijo + "' k=" + k);
            }
        }
        assertEquals(modelo.size(), trie.totalPalabras());
    }

    /** Resultado esperado de sugerir: filtrar por prefijo y ordenar por frecuencia (desc) y luego por el alfabeto del proyecto. */
    private static List<String> esperadoSugerir(java.util.Map<String, Integer> modelo, String prefijo, int k) {
        List<String> candidatas = new ArrayList<>();
        for (String palabra : modelo.keySet()) {
            if (palabra.startsWith(prefijo)) {
                candidatas.add(palabra);
            }
        }
        candidatas.sort((a, b) -> {
            int porFrecuencia = Integer.compare(modelo.get(b), modelo.get(a));
            return porFrecuencia != 0 ? porFrecuencia : compararAlfabeto(a, b);
        });
        return candidatas.subList(0, Math.min(k, candidatas.size()));
    }

    private static int compararAlfabeto(String a, String b) {
        int n = Math.min(a.length(), b.length());
        for (int i = 0; i < n; i++) {
            int diferencia = Alfabeto.posicion(a.charAt(i)) - Alfabeto.posicion(b.charAt(i));
            if (diferencia != 0) {
                return diferencia;
            }
        }
        return a.length() - b.length();
    }

    // ---------- ayudas para ver el recorrido ----------

    @Test
    @DisplayName("letrasEncontradas cuenta las letras que se pueden seguir desde la raiz")
    void letrasEncontradas() {
        insertar("casa", "cama");

        assertEquals(4, trie.letrasEncontradas("casa"));
        assertEquals(4, trie.letrasEncontradas("casas".substring(0, 4)));
        assertEquals(3, trie.letrasEncontradas("casxa"));   // "cas" existe, "x" no
        assertEquals(0, trie.letrasEncontradas("xyz"));
        assertEquals(0, trie.letrasEncontradas(""));
        assertEquals(1, trie.letrasEncontradas("cX"));      // una letra fuera del alfabeto corta el recorrido
    }

    @Test
    @DisplayName("letrasEncontradas en un trie vacio es 0")
    void letrasEncontradasVacio() {
        assertEquals(0, trie.letrasEncontradas("casa"));
    }

    @Test
    @DisplayName("letrasSiguientes da las letras que pueden seguir al prefijo, en orden del alfabeto")
    void letrasSiguientes() {
        insertar("casa", "cama", "casco", "ca\u00f1o");

        assertEquals("ms\u00f1", trie.letrasSiguientes("ca"));   // en el alfabeto del proyecto la enie va despues de la z
        assertEquals("ac", trie.letrasSiguientes("cas"));
        assertEquals("", trie.letrasSiguientes("casa"));          // fin de rama
        assertEquals("", trie.letrasSiguientes("xyz"));           // el camino no existe
        assertEquals("c", trie.letrasSiguientes(""));             // desde la raiz
    }

    @Test
    @DisplayName("Las ayudas del recorrido lanzan NullPointerException con null")
    void ayudasDelRecorridoNull() {
        assertThrows(NullPointerException.class, () -> trie.letrasEncontradas(null));
        assertThrows(NullPointerException.class, () -> trie.letrasSiguientes(null));
    }

    // ---------- corregir ----------

    @Test
    @DisplayName("corregir devuelve primero la palabra exacta (distancia 0)")
    void corregirExacta() {
        trie.insertar("casa", 5);
        trie.insertar("cosa", 500);

        assertArrayEquals(new String[] {"casa", "cosa"}, trie.corregir("casa", 1, 5));
    }

    @Test
    @DisplayName("corregir encuentra letra cambiada, letra de mas y letra faltante")
    void corregirDistanciaUno() {
        trie.insertar("casa");

        assertArrayEquals(new String[] {"casa"}, trie.corregir("cesa", 1, 3));    // una letra cambiada
        assertArrayEquals(new String[] {"casa"}, trie.corregir("casaa", 1, 3));   // una letra de mas
        assertArrayEquals(new String[] {"casa"}, trie.corregir("csa", 1, 3));     // una letra faltante
    }

    @Test
    @DisplayName("corregir respeta la distancia maxima")
    void corregirRespetaDistancia() {
        trie.insertar("casa");

        assertEquals(1, trie.corregir("cesu", 2, 3).length);    // distancia 2
        assertEquals(0, trie.corregir("cesu", 1, 3).length);    // distancia 2 > 1
        assertEquals(0, trie.corregir("xyzw", 2, 3).length);    // distancia 4
    }

    @Test
    @DisplayName("Con distancia maxima 0 solo se encuentra la palabra exacta")
    void corregirDistanciaCero() {
        insertar("casa", "cosa");

        assertArrayEquals(new String[] {"casa"}, trie.corregir("casa", 0, 5));
        assertEquals(0, trie.corregir("casas", 0, 5).length);
    }

    @Test
    @DisplayName("corregir ordena por distancia y, a igual distancia, por frecuencia")
    void corregirOrden() {
        trie.insertar("casa", 10);     // distancia 0
        trie.insertar("cosa", 900);    // distancia 1, muy frecuente
        trie.insertar("cama", 50);     // distancia 1
        trie.insertar("cana", 5);      // distancia 1
        trie.insertar("cosi", 1000);   // distancia 2, la mas frecuente pero la mas lejana

        assertArrayEquals(new String[] {"casa", "cosa", "cama", "cana", "cosi"}, trie.corregir("casa", 2, 10));
    }

    @Test
    @DisplayName("corregir devuelve como maximo k palabras")
    void corregirLimitaAK() {
        insertar("casa", "cosa", "cama", "cana");

        assertEquals(2, trie.corregir("casa", 1, 2).length);
    }

    @Test
    @DisplayName("corregir cuenta una tilde faltante como una sola correccion")
    void corregirTilde() {
        trie.insertar("camión", 20);

        assertArrayEquals(new String[] {"camión"}, trie.corregir("camion", 1, 3));
    }

    @Test
    @DisplayName("corregir en un trie vacio devuelve un arreglo vacio")
    void corregirTrieVacio() {
        assertEquals(0, trie.corregir("casa", 2, 3).length);
    }

    @Test
    @DisplayName("corregir con parametros invalidos lanza IllegalArgumentException")
    void corregirParametrosInvalidos() {
        assertThrows(IllegalArgumentException.class, () -> trie.corregir("casa", -1, 3));
        assertThrows(IllegalArgumentException.class, () -> trie.corregir("casa", 2, 0));
    }

    @Test
    @DisplayName("corregir no modifica el trie")
    void corregirNoModifica() {
        trie.insertar("casa", 3);

        trie.corregir("cosa", 2, 5);

        assertEquals(1, trie.totalPalabras());
        assertEquals(3, trie.frecuencia("casa"));
    }

    @Test
    @DisplayName("corregir encuentra exactamente las palabras a distancia 2 o menos (400 palabras al azar)")
    void corregirContraFuerzaBruta() {
        Random azar = new Random(2);
        List<String> palabras = palabrasAlAzar(azar, 400);
        for (String p : palabras) {
            trie.insertar(p, 1 + azar.nextInt(1000));
        }
        for (int intento = 0; intento < 150; intento++) {
            String consulta = palabrasAlAzar(azar, 1).get(0);

            Set<String> esperado = new LinkedHashSet<>();
            for (String p : palabras) {
                if (distancia(consulta, p) <= 2) {
                    esperado.add(p);
                }
            }
            Set<String> obtenido = new LinkedHashSet<>(Arrays.asList(trie.corregir(consulta, 2, palabras.size())));
            assertEquals(esperado, obtenido, "consulta '" + consulta + "'");
        }
    }

    /** Palabras de 1 a 6 letras con un alfabeto chico (abcdn y la enie), para que haya muchos prefijos y vecinos en comun. */
    private static List<String> palabrasAlAzar(Random azar, int cantidad) {
        String letras = "abcdnñ";
        Set<String> unicas = new LinkedHashSet<>();
        while (unicas.size() < cantidad) {
            StringBuilder sb = new StringBuilder();
            int largo = 1 + azar.nextInt(6);
            for (int i = 0; i < largo; i++) {
                sb.append(letras.charAt(azar.nextInt(letras.length())));
            }
            unicas.add(sb.toString());
        }
        return new ArrayList<>(unicas);
    }

    /** Distancia de edicion (Levenshtein) calculada con la tabla completa, para comparar. */
    private static int distancia(String a, String b) {
        int[][] t = new int[a.length() + 1][b.length() + 1];
        for (int i = 0; i <= a.length(); i++) {
            t[i][0] = i;
        }
        for (int j = 0; j <= b.length(); j++) {
            t[0][j] = j;
        }
        for (int i = 1; i <= a.length(); i++) {
            for (int j = 1; j <= b.length(); j++) {
                int cambiar = t[i - 1][j - 1] + (a.charAt(i - 1) == b.charAt(j - 1) ? 0 : 1);
                t[i][j] = Math.min(cambiar, Math.min(t[i - 1][j], t[i][j - 1]) + 1);
            }
        }
        return t[a.length()][b.length()];
    }

    // ---------- errores ----------

    @Test
    @DisplayName("Un argumento null lanza NullPointerException")
    void argumentoNull() {
        assertThrows(NullPointerException.class, () -> trie.insertar(null));
        assertThrows(NullPointerException.class, () -> trie.buscar(null));
        assertThrows(NullPointerException.class, () -> trie.eliminar(null));
        assertThrows(NullPointerException.class, () -> trie.listarPorPrefijo(null));
        assertThrows(NullPointerException.class, () -> trie.insertar(null, 3));
        assertThrows(NullPointerException.class, () -> trie.frecuencia(null));
        assertThrows(NullPointerException.class, () -> trie.sugerir(null, 3));
        assertThrows(NullPointerException.class, () -> trie.corregir(null, 2, 3));
    }
}
