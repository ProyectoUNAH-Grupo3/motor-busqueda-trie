package com.unahed.proyecto;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.TreeMap;

/**
 * Medicion de rendimiento. Compara el trie y el radix tree del proyecto con
 * dos alternativas de la biblioteca estandar de Java:
 * - ArrayList: se recorre toda la lista, se filtran las palabras con el prefijo y se ordenan por frecuencia.
 * - TreeMap: subMap del prefijo y se ordenan por frecuencia las palabras que caen en el rango.
 *
 * Mide: tiempo de construccion, tiempo de la consulta de autocompletado, tiempo de
 * la correccion (distancia de edicion 2 o menos) y memoria del trie contra el radix.
 * Imprime tablas en formato Markdown.
 *
 * Uso: java -cp target/classes com.unahed.proyecto.Benchmark
 */
public final class Benchmark {

    private static final int[] TAMANOS = {1_000, 10_000, 100_000};
    private static final int[] LARGOS_PREFIJO = {2, 3, 4};
    private static final int CONSULTAS = 200;
    private static final int CORRECCIONES = 40;
    private static final int REPETICIONES = 5;   // cada medicion se repite y se toma el promedio
    private static final int K = 5;
    private static final long SEMILLA = 2026;

    private static long consumido = 0;   // evita que el compilador elimine el codigo medido

    /** Palabra con su frecuencia, para las alternativas de la biblioteca estandar. */
    private record Entrada(String palabra, int frecuencia) {
    }

    private Benchmark() {
    }

    public static void main(String[] args) throws IOException {
        ejecutar(Diccionario.cargarRecurso(), System.out);
    }

    /** Tamanos que se miden: los de la lista que caben en el diccionario y, si no es uno de ellos, el diccionario completo. */
    static int[] tamanosPara(int palabras) {
        int[] tamanos = new int[TAMANOS.length + 1];
        int cantidad = 0;
        for (int tamano : TAMANOS) {
            if (tamano <= palabras) {
                tamanos[cantidad++] = tamano;
            }
        }
        if (cantidad == 0 || tamanos[cantidad - 1] < palabras) {
            tamanos[cantidad++] = palabras;
        }
        return java.util.Arrays.copyOf(tamanos, cantidad);
    }

    /** Mide con el diccionario dado e imprime las tablas en formato Markdown en la salida indicada. */
    public static void ejecutar(Diccionario completo, java.io.PrintStream salida) {
        if (completo.tamano() == 0) {
            throw new IllegalArgumentException("El diccionario esta vacio.");
        }
        salida.println("# Resultados de rendimiento");
        salida.println();
        salida.println("Java " + System.getProperty("java.version") + ", " + Runtime.getRuntime().availableProcessors()
                + " procesadores. Diccionario: " + completo.tamano() + " palabras. k = " + K + ".");
        salida.println("Cada tiempo es el promedio de " + REPETICIONES + " repeticiones despues de una de calentamiento.");

        StringBuilder construccion = new StringBuilder();
        StringBuilder consultas = new StringBuilder();
        StringBuilder correccion = new StringBuilder();
        StringBuilder memoria = new StringBuilder();
        construccion.append("| Palabras | Trie (ms) | Radix (ms) | ArrayList (ms) | TreeMap (ms) |\n|---:|---:|---:|---:|---:|\n");
        consultas.append("| Palabras | Largo del prefijo | Trie (us) | Radix (us) | ArrayList (us) | TreeMap (us) |\n|---:|---:|---:|---:|---:|---:|\n");
        correccion.append("| Palabras | Trie (ms) | Recorrer ArrayList (ms) |\n|---:|---:|---:|\n");
        memoria.append("| Palabras | Nodos del trie | Nodos del radix | Memoria del trie (MB) | Memoria del radix (MB) |\n|---:|---:|---:|---:|---:|\n");

        for (int tamano : tamanosPara(completo.tamano())) {
            int n = tamano;
            // Las palabras se insertan en orden aleatorio (si no, la lista ya vendria ordenada por frecuencia)
            Entrada[] datos = mezclar(completo, n);

            construccion.append(construir(datos, n));

            Trie trie = new Trie();
            RadixTree radix = new RadixTree();
            List<Entrada> lista = new ArrayList<>();
            TreeMap<String, Integer> mapa = new TreeMap<>();
            for (Entrada e : datos) {
                trie.insertar(e.palabra(), e.frecuencia());
                radix.insertar(e.palabra(), e.frecuencia());
                lista.add(e);
                mapa.put(e.palabra(), e.frecuencia());
            }

            for (int largo : LARGOS_PREFIJO) {
                consultas.append(consultarPrefijos(n, largo, datos, trie, radix, lista, mapa));
            }
            correccion.append(corregir(n, datos, trie, lista));
            memoria.append(memoria(n, datos, trie, radix));
        }

        salida.println("\n## Construccion\n\n" + construccion);
        salida.println("## Autocompletado: tiempo por consulta (top " + K + " por frecuencia)\n\n" + consultas);
        salida.println("## Correccion (distancia de edicion 2 o menos): tiempo por consulta\n\n" + correccion);
        salida.println("## Memoria\n\n" + memoria
                + "La memoria se mide con Runtime (heap usado despues de construir menos antes); es aproximada.\n");
        if (consumido == 42) {
            salida.println();   // nunca ocurre; solo usa la variable
        }
    }

    // ---------- datos ----------

    private static Entrada[] mezclar(Diccionario d, int n) {
        Entrada[] datos = new Entrada[n];
        for (int i = 0; i < n; i++) {
            datos[i] = new Entrada(d.palabra(i), d.frecuencia(i));
        }
        Random azar = new Random(SEMILLA);
        for (int i = n - 1; i > 0; i--) {
            int j = azar.nextInt(i + 1);
            Entrada tmp = datos[i];
            datos[i] = datos[j];
            datos[j] = tmp;
        }
        return datos;
    }

    // ---------- construccion ----------

    private static String construir(Entrada[] datos, int n) {
        double[] ms = new double[4];
        for (int r = -1; r < REPETICIONES; r++) {   // r = -1 es el calentamiento
            long t0 = System.nanoTime();
            Trie trie = new Trie();
            for (Entrada e : datos) {
                trie.insertar(e.palabra(), e.frecuencia());
            }
            long t1 = System.nanoTime();
            RadixTree radix = new RadixTree();
            for (Entrada e : datos) {
                radix.insertar(e.palabra(), e.frecuencia());
            }
            long t2 = System.nanoTime();
            List<Entrada> lista = new ArrayList<>();
            for (Entrada e : datos) {
                lista.add(e);
            }
            long t3 = System.nanoTime();
            TreeMap<String, Integer> mapa = new TreeMap<>();
            for (Entrada e : datos) {
                mapa.put(e.palabra(), e.frecuencia());
            }
            long t4 = System.nanoTime();
            consumido += trie.totalPalabras() + radix.totalPalabras() + lista.size() + mapa.size();
            if (r >= 0) {
                ms[0] += (t1 - t0) / 1e6;
                ms[1] += (t2 - t1) / 1e6;
                ms[2] += (t3 - t2) / 1e6;
                ms[3] += (t4 - t3) / 1e6;
            }
        }
        return String.format(Locale.ROOT, "| %,d | %.1f | %.1f | %.1f | %.1f |%n", n,
                ms[0] / REPETICIONES, ms[1] / REPETICIONES, ms[2] / REPETICIONES, ms[3] / REPETICIONES);
    }

    // ---------- autocompletado ----------

    private static String consultarPrefijos(int n, int largo, Entrada[] datos, Trie trie, RadixTree radix,
            List<Entrada> lista, TreeMap<String, Integer> mapa) {
        Random azar = new Random(SEMILLA + largo);
        String[] prefijos = new String[CONSULTAS];
        for (int i = 0; i < CONSULTAS; i++) {
            String palabra = datos[azar.nextInt(n)].palabra();
            prefijos[i] = palabra.substring(0, Math.min(largo, palabra.length()));
        }

        // Comprobacion: las cuatro alternativas deben dar las mismas frecuencias
        for (String prefijo : prefijos) {
            int[] esperado = frecuencias(trie, trie.sugerir(prefijo, K));
            comprobar(esperado, frecuencias(trie, radix.sugerir(prefijo, K)), "radix", prefijo);
            comprobar(esperado, frecuenciasDe(sugerirLista(lista, prefijo)), "ArrayList", prefijo);
            comprobar(esperado, frecuenciasDe(sugerirMapa(mapa, prefijo)), "TreeMap", prefijo);
        }

        double[] us = new double[4];
        for (int r = -1; r < REPETICIONES; r++) {
            long a = 0;
            long t0 = System.nanoTime();
            for (String p : prefijos) {
                a += trie.sugerir(p, K).length;
            }
            long t1 = System.nanoTime();
            for (String p : prefijos) {
                a += radix.sugerir(p, K).length;
            }
            long t2 = System.nanoTime();
            for (String p : prefijos) {
                a += sugerirLista(lista, p).size();
            }
            long t3 = System.nanoTime();
            for (String p : prefijos) {
                a += sugerirMapa(mapa, p).size();
            }
            long t4 = System.nanoTime();
            consumido += a;
            if (r >= 0) {
                us[0] += (t1 - t0) / 1e3 / CONSULTAS;
                us[1] += (t2 - t1) / 1e3 / CONSULTAS;
                us[2] += (t3 - t2) / 1e3 / CONSULTAS;
                us[3] += (t4 - t3) / 1e3 / CONSULTAS;
            }
        }
        return String.format(Locale.ROOT, "| %,d | %d | %.1f | %.1f | %.1f | %.1f |%n", n, largo,
                us[0] / REPETICIONES, us[1] / REPETICIONES, us[2] / REPETICIONES, us[3] / REPETICIONES);
    }

    /** ArrayList: recorre todo, se queda con las palabras del prefijo y las ordena por frecuencia (mayor primero). */
    private static List<Entrada> sugerirLista(List<Entrada> lista, String prefijo) {
        List<Entrada> coincidencias = new ArrayList<>();
        for (Entrada e : lista) {
            if (e.palabra().startsWith(prefijo)) {
                coincidencias.add(e);
            }
        }
        return primeras(coincidencias);
    }

    /** TreeMap: subMap con el rango del prefijo y luego se ordena por frecuencia. */
    private static List<Entrada> sugerirMapa(TreeMap<String, Integer> mapa, String prefijo) {
        List<Entrada> coincidencias = new ArrayList<>();
        for (var entrada : mapa.subMap(prefijo, true, prefijo + Character.MAX_VALUE, true).entrySet()) {
            coincidencias.add(new Entrada(entrada.getKey(), entrada.getValue()));
        }
        return primeras(coincidencias);
    }

    private static List<Entrada> primeras(List<Entrada> coincidencias) {
        Collections.sort(coincidencias, (x, y) -> Integer.compare(y.frecuencia(), x.frecuencia()));
        return coincidencias.subList(0, Math.min(K, coincidencias.size()));
    }

    private static int[] frecuencias(Trie trie, String[] palabras) {
        int[] f = new int[palabras.length];
        for (int i = 0; i < f.length; i++) {
            f[i] = trie.frecuencia(palabras[i]);
        }
        return f;
    }

    private static int[] frecuenciasDe(List<Entrada> entradas) {
        int[] f = new int[entradas.size()];
        for (int i = 0; i < f.length; i++) {
            f[i] = entradas.get(i).frecuencia();
        }
        return f;
    }

    private static void comprobar(int[] esperado, int[] obtenido, String quien, String prefijo) {
        if (!java.util.Arrays.equals(esperado, obtenido)) {
            throw new IllegalStateException("Resultados distintos en " + quien + " para el prefijo '" + prefijo + "'");
        }
    }

    // ---------- correccion ----------

    private static String corregir(int n, Entrada[] datos, Trie trie, List<Entrada> lista) {
        Random azar = new Random(SEMILLA + 99);
        String[] consultas = new String[CORRECCIONES];
        for (int i = 0; i < CORRECCIONES; i++) {
            consultas[i] = conErrores(datos[azar.nextInt(n)].palabra(), azar);
        }
        // Comprobacion: el trie y el recorrido de la lista encuentran las mismas palabras (conjunto, sin ordenar)
        for (String q : consultas) {
            int enLista = 0;
            for (Entrada e : lista) {
                if (distanciaMenorOIgual(q, e.palabra(), 2)) {
                    enLista++;
                }
            }
            int enTrie = trie.corregir(q, 2, n).length;
            if (enLista != enTrie) {
                throw new IllegalStateException("Correccion distinta para '" + q + "': trie " + enTrie + ", lista " + enLista);
            }
        }

        double[] ms = new double[2];
        for (int r = -1; r < REPETICIONES; r++) {
            long a = 0;
            long t0 = System.nanoTime();
            for (String q : consultas) {
                a += trie.corregir(q, 2, K).length;
            }
            long t1 = System.nanoTime();
            for (String q : consultas) {
                for (Entrada e : lista) {
                    if (distanciaMenorOIgual(q, e.palabra(), 2)) {
                        a++;
                    }
                }
            }
            long t2 = System.nanoTime();
            consumido += a;
            if (r >= 0) {
                ms[0] += (t1 - t0) / 1e6 / CORRECCIONES;
                ms[1] += (t2 - t1) / 1e6 / CORRECCIONES;
            }
        }
        return String.format(Locale.ROOT, "| %,d | %.3f | %.3f |%n", n, ms[0] / REPETICIONES, ms[1] / REPETICIONES);
    }

    /** Cambia, borra o agrega entre 1 y 2 letras de la palabra. */
    private static String conErrores(String palabra, Random azar) {
        StringBuilder sb = new StringBuilder(palabra);
        int errores = 1 + azar.nextInt(2);
        for (int e = 0; e < errores; e++) {
            int pos = azar.nextInt(sb.length());
            char letra = Alfabeto.letra(azar.nextInt(26));
            switch (azar.nextInt(3)) {
                case 0 -> sb.setCharAt(pos, letra);
                case 1 -> {
                    if (sb.length() > 1) {
                        sb.deleteCharAt(pos);
                    }
                }
                default -> sb.insert(pos, letra);
            }
        }
        return sb.toString();
    }

    /** Distancia de edicion completa entre dos palabras (tabla de programacion dinamica), comparada con el limite. */
    static boolean distanciaMenorOIgual(String a, String b, int limite) {
        if (Math.abs(a.length() - b.length()) > limite) {
            return false;   // diferencia de largo ya mayor que el limite
        }
        int[] anterior = new int[b.length() + 1];
        int[] actual = new int[b.length() + 1];
        for (int j = 0; j <= b.length(); j++) {
            anterior[j] = j;
        }
        for (int i = 1; i <= a.length(); i++) {
            actual[0] = i;
            for (int j = 1; j <= b.length(); j++) {
                int cambiar = anterior[j - 1] + (a.charAt(i - 1) == b.charAt(j - 1) ? 0 : 1);
                actual[j] = Math.min(Math.min(actual[j - 1] + 1, anterior[j] + 1), cambiar);
            }
            int[] tmp = anterior;
            anterior = actual;
            actual = tmp;
        }
        return anterior[b.length()] <= limite;
    }

    // ---------- memoria ----------

    private static String memoria(int n, Entrada[] datos, Trie trie, RadixTree radix) {
        double mbTrie = bytesUsados(() -> {
            Trie t = new Trie();
            for (Entrada e : datos) {
                t.insertar(e.palabra(), e.frecuencia());
            }
            return t;
        }) / 1e6;
        double mbRadix = bytesUsados(() -> {
            RadixTree t = new RadixTree();
            for (Entrada e : datos) {
                t.insertar(e.palabra(), e.frecuencia());
            }
            return t;
        }) / 1e6;
        return String.format(Locale.ROOT, "| %,d | %,d | %,d | %.1f | %.1f |%n", n, trie.totalNodos(),
                radix.totalNodos(), mbTrie, mbRadix);
    }

    /** Heap usado por el objeto que construye la tarea (aproximado). */
    private static long bytesUsados(java.util.function.Supplier<Object> construir) {
        long mejor = Long.MAX_VALUE;
        for (int i = 0; i < 3; i++) {
            System.gc();
            long antes = usado();
            Object objeto = construir.get();
            System.gc();
            long despues = usado();
            consumido += objeto.hashCode() & 1;
            mejor = Math.min(mejor, despues - antes);
        }
        return mejor;
    }

    private static long usado() {
        Runtime rt = Runtime.getRuntime();
        return rt.totalMemory() - rt.freeMemory();
    }
}
