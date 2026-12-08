package com.unahed.proyecto;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

/**
 * Lista de palabras en espanol con su frecuencia de uso. El archivo del
 * proyecto (diccionario_es.txt) tiene una palabra por linea con el formato
 * "palabra frecuencia" (tambien se aceptan tabulador, coma o punto y coma) y esta
 * ordenado de la mas a la menos frecuente.
 */
public final class Diccionario {

    public static final String RECURSO = "/diccionario_es.txt";

    private String[] palabras = new String[1024];
    private int[] frecuencias = new int[1024];
    private int cantidad = 0;

    /** Carga el diccionario incluido en el proyecto. */
    public static Diccionario cargarRecurso() throws IOException {
        try (InputStream entrada = Diccionario.class.getResourceAsStream(RECURSO)) {
            if (entrada == null) {
                throw new IOException("No se encontro el recurso " + RECURSO);
            }
            return leer(new InputStreamReader(entrada, StandardCharsets.UTF_8));
        }
    }

    /**
     * Lee lineas "palabra frecuencia". Se ignoran las lineas vacias, las que empiezan
     * con # y las que tienen un formato, una palabra o una frecuencia no validos.
     */
    public static Diccionario leer(Reader origen) throws IOException {
        Diccionario d = new Diccionario();
        BufferedReader lector = new BufferedReader(origen);
        String linea;
        while ((linea = lector.readLine()) != null) {
            linea = linea.replace("\uFEFF", "").trim();   // algunos editores de Windows agregan una marca al inicio del archivo
            int espacio = ultimoSeparador(linea);
            if (linea.isEmpty() || linea.charAt(0) == '#' || espacio < 1) {
                continue;
            }
            String palabra = Alfabeto.normalizar(linea.substring(0, espacio));
            if (palabra.isEmpty() || !Alfabeto.esValida(palabra)) {
                continue;
            }
            try {
                int frecuencia = Integer.parseInt(linea.substring(espacio + 1).trim());
                if (frecuencia >= 1) {
                    d.agregar(palabra, frecuencia);
                }
            } catch (NumberFormatException e) {
                // frecuencia no numerica: se ignora la linea
            }
        }
        return d;
    }

    /** Posicion del ultimo espacio, tabulador, coma o punto y coma (lo que separa la palabra de su frecuencia). */
    private static int ultimoSeparador(String linea) {
        int posicion = -1;
        for (char separador : new char[] {' ', '\t', ',', ';'}) {
            posicion = Math.max(posicion, linea.lastIndexOf(separador));
        }
        return posicion;
    }

    private void agregar(String palabra, int frecuencia) {
        if (cantidad == palabras.length) {
            palabras = Arrays.copyOf(palabras, cantidad * 2);
            frecuencias = Arrays.copyOf(frecuencias, cantidad * 2);
        }
        palabras[cantidad] = palabra;
        frecuencias[cantidad] = frecuencia;
        cantidad++;
    }

    public int tamano() {
        return cantidad;
    }

    public String palabra(int indice) {
        if (indice < 0 || indice >= cantidad) {
            throw new IndexOutOfBoundsException("indice " + indice);
        }
        return palabras[indice];
    }

    public int frecuencia(int indice) {
        if (indice < 0 || indice >= cantidad) {
            throw new IndexOutOfBoundsException("indice " + indice);
        }
        return frecuencias[indice];
    }

    /** Inserta en el trie las primeras "limite" palabras (o todas si hay menos). */
    public void cargarEn(Trie trie, int limite) {
        for (int i = 0; i < Math.min(limite, cantidad); i++) {
            trie.insertar(palabras[i], frecuencias[i]);
        }
    }

    public void cargarEn(Trie trie) {
        cargarEn(trie, cantidad);
    }
}
