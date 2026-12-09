package com.unahed.proyecto;

import java.util.Objects;
public class RadixTree {

    private final NodoRadix raiz = new NodoRadix("");
    private int palabras = 0;
    public void insertar(String palabra) {
        insertarInterno(palabra, 1, false);
    }
    public void insertar(String palabra, int frecuencia) {
        if (frecuencia < 1) {
            throw new IllegalArgumentException("La frecuencia debe ser 1 o mayor.");
        }
        insertarInterno(palabra, frecuencia, true);
    }

    private void insertarInterno(String palabra, int frecuencia, boolean reemplazar) {
        if (palabra.isEmpty() || !Alfabeto.esValida(palabra)) {
            throw new IllegalArgumentException("La palabra debe tener solo letras del alfabeto: " + palabra);
        }
        NodoRadix[] camino = new NodoRadix[palabra.length() + 1];
        int cantidad = 0;
        NodoRadix actual = raiz;
        camino[cantidad++] = actual;
        int pos = 0;   // cuantas letras de la palabra ya estan cubiertas por el camino
        while (pos < palabra.length()) {
            NodoRadix hijo = buscarHijo(actual, palabra.charAt(pos));
            if (hijo == null) {
                // Ninguna arista empieza con esta letra: se crea una con todo lo que falta
                NodoRadix nuevo = new NodoRadix(palabra.substring(pos));
                nuevo.esFin = true;
                nuevo.frecuencia = frecuencia;
                nuevo.maxFrecuencia = frecuencia;
                agregarHijo(actual, nuevo);
                palabras++;
                recalcularMaxFrecuencia(camino, cantidad);
                return;
            }
            int comun = letrasEnComun(hijo.etiqueta, palabra, pos);
            if (comun < hijo.etiqueta.length()) {
                dividir(hijo, comun);
            }
            actual = hijo;
            camino[cantidad++] = actual;
            pos += comun;
        }
        boolean cambio = false;
        if (!actual.esFin) {
            actual.esFin = true;
            actual.frecuencia = frecuencia;
            palabras++;
            cambio = true;
        } else if (reemplazar) {
            actual.frecuencia = frecuencia;
            cambio = true;
        }
        if (cambio) {
            recalcularMaxFrecuencia(camino, cantidad);
        }
    }
    private void recalcularMaxFrecuencia(NodoRadix[] camino, int cantidad) {
        for (int i = cantidad - 1; i >= 0; i--) {
            NodoRadix nodo = camino[i];
            int max = nodo.esFin ? nodo.frecuencia : 0;
            for (int j = 0; j < nodo.hijos.length; j++) {
                if (nodo.hijos[j].maxFrecuencia > max) {
                    max = nodo.hijos[j].maxFrecuencia;
                }
            }
            nodo.maxFrecuencia = max;
        }
    }
    private void dividir(NodoRadix nodo, int cuantas) {
        NodoRadix resto = new NodoRadix(nodo.etiqueta.substring(cuantas));
        resto.esFin = nodo.esFin;
        resto.frecuencia = nodo.frecuencia;
        resto.maxFrecuencia = nodo.maxFrecuencia;   // el resto conserva todo el subarbol de antes
        resto.hijos = nodo.hijos;

        nodo.etiqueta = nodo.etiqueta.substring(0, cuantas);
        nodo.esFin = false;
        nodo.frecuencia = 0;
        nodo.hijos = new NodoRadix[] {resto};
    }

    private int letrasEnComun(String etiqueta, String palabra, int desde) {
        int i = 0;
        while (i < etiqueta.length() && desde + i < palabra.length()
                && etiqueta.charAt(i) == palabra.charAt(desde + i)) {
            i++;
        }
        return i;
    }

    private NodoRadix buscarHijo(NodoRadix nodo, char primera) {
        for (int i = 0; i < nodo.hijos.length; i++) {
            if (nodo.hijos[i].etiqueta.charAt(0) == primera) {
                return nodo.hijos[i];
            }
        }
        return null;
    }
    private void agregarHijo(NodoRadix padre, NodoRadix nuevo) {
        int cantidad = padre.hijos.length;
        NodoRadix[] ampliado = new NodoRadix[cantidad + 1];
        int posNuevo = Alfabeto.posicion(nuevo.etiqueta.charAt(0));
        int i = 0;
        while (i < cantidad && Alfabeto.posicion(padre.hijos[i].etiqueta.charAt(0)) < posNuevo) {
            ampliado[i] = padre.hijos[i];
            i++;
        }
        ampliado[i] = nuevo;
        for (; i < cantidad; i++) {
            ampliado[i + 1] = padre.hijos[i];
        }
        padre.hijos = ampliado;
    }

    /** Nodo al que llega exactamente la palabra, o null si no hay un nodo que termine ahi. */
    private NodoRadix localizar(String palabra) {
        NodoRadix actual = raiz;
        int pos = 0;
        while (pos < palabra.length()) {
            NodoRadix hijo = buscarHijo(actual, palabra.charAt(pos));
            if (hijo == null || !palabra.startsWith(hijo.etiqueta, pos)) {
                return null;
            }
            pos += hijo.etiqueta.length();
            actual = hijo;
        }
        return actual;
    }

    public boolean buscar(String palabra) {
        NodoRadix nodo = localizar(palabra);
        return nodo != null && nodo.esFin;
    }

    public int frecuencia(String palabra) {
        NodoRadix nodo = localizar(palabra);
        return (nodo != null && nodo.esFin) ? nodo.frecuencia : 0;
    }

    public int totalPalabras() {
        return palabras;
    }

    /** Cantidad de nodos, contando la raiz. */
    public int totalNodos() {
        return contarNodos(raiz);
    }

    /** Mayor frecuencia de todo el arbol (0 si esta vacio). Es package-private: la usan las pruebas. */
    int maxFrecuencia() {
        return raiz.maxFrecuencia;
    }

    private int contarNodos(NodoRadix nodo) {
        int total = 1;
        for (int i = 0; i < nodo.hijos.length; i++) {
            total += contarNodos(nodo.hijos[i]);
        }
        return total;
    }

    /** Las k palabras mas frecuentes con ese prefijo (mismo orden y desempate que Trie.sugerir). */
    public String[] sugerir(String prefijo, int k) {
        if (k < 1) {
            throw new IllegalArgumentException("k debe ser 1 o mayor.");
        }
        if (palabras == 0) {
            Objects.requireNonNull(prefijo, "prefijo");
            return new String[0];
        }
        NodoRadix actual = raiz;
        StringBuilder camino = new StringBuilder();
        int pos = 0;
        while (pos < prefijo.length()) {
            NodoRadix hijo = buscarHijo(actual, prefijo.charAt(pos));
            if (hijo == null) {
                return new String[0];
            }
            // El prefijo puede terminar a la mitad de una arista: solo se compara lo que cabe
            int comparar = Math.min(hijo.etiqueta.length(), prefijo.length() - pos);
            if (!prefijo.regionMatches(pos, hijo.etiqueta, 0, comparar)) {
                return new String[0];
            }
            // Todas las palabras de abajo empiezan con la arista completa
            camino.append(hijo.etiqueta);
            actual = hijo;
            pos += comparar;
        }
        TopK mejores = new TopK(Math.min(k, palabras));
        recorrer(actual, camino, mejores);
        return mejores.palabras();
    }

    private void recorrer(NodoRadix nodo, StringBuilder camino, TopK mejores) {
        if (!mejores.admite(nodo.maxFrecuencia)) {
            return;
        }
        if (nodo.esFin && mejores.admite(nodo.frecuencia)) {
            mejores.ofrecer(camino.toString(), nodo.frecuencia);
        }
        for (int i = 0; i < nodo.hijos.length; i++) {
            int largo = camino.length();
            camino.append(nodo.hijos[i].etiqueta);
            recorrer(nodo.hijos[i], camino, mejores);
            camino.setLength(largo);
        }
    }
}
