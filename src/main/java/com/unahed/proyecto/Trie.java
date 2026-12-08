package com.unahed.proyecto;
/**
 * Trie (arbol de prefijos). Base: Acxel Fabricio Canales Caceres, 20241000716.
 * Ampliado con el alfabeto espanol, la frecuencia de uso, las sugerencias
 * (autocompletado) y el corrector por distancia de edicion.
 */

public class Trie implements TDATrie {
    private NodoTrie raiz = new NodoTrie();
    private int palabras = 0;

    // Insertar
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
        // Se valida antes de tocar el arbol, para no dejar una rama a medias
        if (palabra.isEmpty() || !Alfabeto.esValida(palabra)) {
            throw new IllegalArgumentException("La palabra debe tener solo letras del alfabeto: " + palabra);
        }
        // camino[i] es el nodo al que se llega despues de leer i letras (camino[0] es la raiz)
        NodoTrie[] camino = new NodoTrie[palabra.length() + 1];
        NodoTrie actual = raiz;
        camino[0] = actual;
        for (int i = 0; i < palabra.length(); i++) {
            int idx = Alfabeto.posicion(palabra.charAt(i));
            if (actual.hijos[idx] == null) {
                actual.hijos[idx] = new NodoTrie();
            }
            actual = actual.hijos[idx];
            camino[i + 1] = actual;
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
            // De la palabra hacia la raiz, para que cada nodo conozca la mayor frecuencia de su subarbol
            for (int i = camino.length - 1; i >= 0; i--) {
                recalcularMaxFrecuencia(camino[i]);
            }
        }
    }

    /** Pone en el nodo la mayor frecuencia entre su palabra (si la tiene) y la de sus hijos. */
    private void recalcularMaxFrecuencia(NodoTrie nodo) {
        int max = nodo.esFin ? nodo.frecuencia : 0;
        for (int i = 0; i < Alfabeto.TAMANO; i++) {
            if (nodo.hijos[i] != null && nodo.hijos[i].maxFrecuencia > max) {
                max = nodo.hijos[i].maxFrecuencia;
            }
        }
        nodo.maxFrecuencia = max;
    }

    // Buscar
    public boolean buscar(String palabra) {
        NodoTrie nodo = obtenerNodo(palabra);
        return nodo != null && nodo.esFin;
    }

    public int frecuencia(String palabra) {
        NodoTrie nodo = obtenerNodo(palabra);
        return (nodo != null && nodo.esFin) ? nodo.frecuencia : 0;
    }

    public int totalPalabras() {
        return palabras;
    }

    /** Cantidad de nodos del arbol, contando la raiz (sirve para comparar memoria). */
    public int totalNodos() {
        return contarNodos(raiz);
    }

    /** Mayor frecuencia de todo el trie (0 si esta vacio). Es package-private: la usan las pruebas. */
    int maxFrecuencia() {
        return raiz.maxFrecuencia;
    }

    private int contarNodos(NodoTrie nodo) {
        int total = 1;
        for (int i = 0; i < Alfabeto.TAMANO; i++) {
            if (nodo.hijos[i] != null) {
                total += contarNodos(nodo.hijos[i]);
            }
        }
        return total;
    }

    /** Cuantas letras del texto se pueden seguir desde la raiz (el recorrido se detiene en la primera sin rama). */
    public int letrasEncontradas(String texto) {
        NodoTrie actual = raiz;
        int i = 0;
        while (i < texto.length()) {
            int idx = Alfabeto.posicion(texto.charAt(i));
            if (idx < 0 || actual.hijos[idx] == null) {
                break;
            }
            actual = actual.hijos[idx];
            i++;
        }
        return i;
    }

    /** Letras que pueden seguir al prefijo, en el orden del alfabeto (vacio si el camino no existe). */
    public String letrasSiguientes(String prefijo) {
        NodoTrie nodo = obtenerNodo(prefijo);
        StringBuilder letras = new StringBuilder();
        if (nodo != null) {
            for (int i = 0; i < Alfabeto.TAMANO; i++) {
                if (nodo.hijos[i] != null) {
                    letras.append(Alfabeto.letra(i));
                }
            }
        }
        return letras.toString();
    }

    // Auxiliar: nodo al que llega el prefijo, o null si ese camino no existe
    private NodoTrie obtenerNodo(String prefijo) {
        NodoTrie actual = raiz;
        for (int i = 0; i < prefijo.length(); i++) {
            int idx = Alfabeto.posicion(prefijo.charAt(i));
            if (idx < 0 || actual.hijos[idx] == null) {
                return null;
            }
            actual = actual.hijos[idx];
        }
        return actual;
    }

    // Eliminar
    public boolean eliminar(String palabra) {
        if (!buscar(palabra)) {
            return false; // no existe, nada que borrar
        }
        eliminarRec(raiz, palabra, 0);
        palabras--;
        return true;
    }

    // Devuelve true si el nodo "nodo" puede borrarse del padre
    private boolean eliminarRec(NodoTrie nodo, String palabra, int nivel) {
        if (nivel == palabra.length()) {
            nodo.esFin = false;              // ya no es fin de palabra
            nodo.frecuencia = 0;
            recalcularMaxFrecuencia(nodo);
            return !tieneHijos(nodo);        // borrable si no tiene hijos
        }
        int idx = Alfabeto.posicion(palabra.charAt(nivel));
        NodoTrie hijo = nodo.hijos[idx];
        boolean borrable = eliminarRec(hijo, palabra, nivel + 1);
        if (borrable) {
            nodo.hijos[idx] = null;          // cortamos la rama sobrante
        }
        recalcularMaxFrecuencia(nodo);       // el hijo pudo perder su palabra mas frecuente
        return borrable && !nodo.esFin && !tieneHijos(nodo);
    }

    private boolean tieneHijos(NodoTrie nodo) {
        for (int i = 0; i < Alfabeto.TAMANO; i++) {
            if (nodo.hijos[i] != null) {
                return true;
            }
        }
        return false;
    }

    // d) Listar por prefijo
    public void listarPorPrefijo(String prefijo) {
        NodoTrie nodo = obtenerNodo(prefijo);
        if (nodo == null || (!nodo.esFin && !tieneHijos(nodo))) {
            System.out.println("No hay palabras con ese prefijo.");
            return;
        }
        recolectar(nodo, prefijo);
    }

    private void recolectar(NodoTrie nodo, String acumulado) {
        if (nodo.esFin) {
            System.out.println(acumulado);
        }
        for (int i = 0; i < Alfabeto.TAMANO; i++) {
            if (nodo.hijos[i] != null) {
                recolectar(nodo.hijos[i], acumulado + Alfabeto.letra(i));
            }
        }
    }

    // e) Autocompletado: las k palabras mas frecuentes con ese prefijo
    public String[] sugerir(String prefijo, int k) {
        if (k < 1) {
            throw new IllegalArgumentException("k debe ser 1 o mayor.");
        }
        NodoTrie nodo = obtenerNodo(prefijo);
        if (nodo == null || palabras == 0) {
            return new String[0];
        }
        // Nunca puede haber mas resultados que palabras guardadas
        TopK mejores = new TopK(Math.min(k, palabras));
        recorrerSugerencias(nodo, new StringBuilder(prefijo), mejores);
        return mejores.palabras();
    }

    private void recorrerSugerencias(NodoTrie nodo, StringBuilder actual, TopK mejores) {
        // Poda: si la mejor palabra de esta rama no entraria en la lista, ninguna de la rama entra.
        // Las ramas se visitan en orden del alfabeto, asi que en un empate ya gano la que se vio antes.
        if (!mejores.admite(nodo.maxFrecuencia)) {
            return;
        }
        if (nodo.esFin && mejores.admite(nodo.frecuencia)) {
            mejores.ofrecer(actual.toString(), nodo.frecuencia);
        }
        for (int i = 0; i < Alfabeto.TAMANO; i++) {
            if (nodo.hijos[i] != null) {
                actual.append(Alfabeto.letra(i));
                recorrerSugerencias(nodo.hijos[i], actual, mejores);
                actual.setLength(actual.length() - 1);
            }
        }
    }

    // f) Corrector: palabras a distancia de edicion <= maxDistancia
    public String[] corregir(String palabra, int maxDistancia, int k) {
        if (maxDistancia < 0 || k < 1) {
            throw new IllegalArgumentException("maxDistancia debe ser 0 o mayor y k debe ser 1 o mayor.");
        }
        int n = palabra.length();
        if (palabras == 0) {
            return new String[0];
        }
        TopK mejores = new TopK(Math.min(k, palabras));

        // Fila 0 de la tabla de distancias: transformar "" en cada prefijo de la palabra cuesta j
        int[] fila = new int[n + 1];
        for (int j = 0; j <= n; j++) {
            fila[j] = j;
        }
        StringBuilder actual = new StringBuilder();
        for (int i = 0; i < Alfabeto.TAMANO; i++) {
            if (raiz.hijos[i] != null) {
                buscarCercanas(raiz.hijos[i], Alfabeto.letra(i), palabra, fila, maxDistancia, actual, mejores);
            }
        }
        return mejores.palabras();
    }

    /**
     * Baja por el trie calculando, letra a letra, una fila de la tabla de distancia
     * de edicion (Levenshtein) entre la palabra buscada y el camino recorrido.
     * Si todos los valores de la fila superan maxDistancia, ninguna palabra de esa
     * rama puede quedar lo bastante cerca y se poda.
     */
    private void buscarCercanas(NodoTrie nodo, char letra, String palabra, int[] filaAnterior,
            int maxDistancia, StringBuilder actual, TopK mejores) {
        int n = palabra.length();
        int[] fila = new int[n + 1];
        fila[0] = filaAnterior[0] + 1;
        int minimo = fila[0];
        for (int j = 1; j <= n; j++) {
            int costoCambiar = (palabra.charAt(j - 1) == letra) ? 0 : 1;
            int insertar = fila[j - 1] + 1;
            int borrar = filaAnterior[j] + 1;
            int cambiar = filaAnterior[j - 1] + costoCambiar;
            fila[j] = Math.min(Math.min(insertar, borrar), cambiar);
            minimo = Math.min(minimo, fila[j]);
        }

        actual.append(letra);
        int distancia = fila[n];
        if (nodo.esFin && distancia <= maxDistancia) {
            // Menor distancia primero; a igual distancia, mayor frecuencia (2^32 separa las distancias)
            long puntaje = (long) (maxDistancia - distancia) * (1L << 32) + nodo.frecuencia;
            if (mejores.admite(puntaje)) {
                mejores.ofrecer(actual.toString(), puntaje);
            }
        }
        if (minimo <= maxDistancia) {
            for (int i = 0; i < Alfabeto.TAMANO; i++) {
                if (nodo.hijos[i] != null) {
                    buscarCercanas(nodo.hijos[i], Alfabeto.letra(i), palabra, fila, maxDistancia, actual, mejores);
                }
            }
        }
        actual.setLength(actual.length() - 1);
    }
}
