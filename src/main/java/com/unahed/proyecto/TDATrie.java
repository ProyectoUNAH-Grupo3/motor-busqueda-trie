package com.unahed.proyecto;

/**
 * TDA Trie: conjunto sin repetidos de palabras escritas con el alfabeto del
 * proyecto (a-z, enie, vocales con tilde y u con dieresis; ver Alfabeto).
 * Cada palabra tiene una frecuencia de uso (entero mayor o igual a 1).
 *
 * Un argumento null produce NullPointerException. Una palabra que se quiere
 * insertar con un caracter fuera del alfabeto produce IllegalArgumentException;
 * al consultar, una palabra con un caracter fuera del alfabeto simplemente no existe.
 */
public interface TDATrie {

    /**
     * Pre: palabra tiene una o mas letras del alfabeto.
     * Post: la palabra pertenece al conjunto. Si no estaba, su frecuencia es 1;
     * si ya estaba, no cambia nada.
     */
    void insertar(String palabra);

    /**
     * Pre: palabra tiene una o mas letras del alfabeto y frecuencia es 1 o mayor
     * (si no, IllegalArgumentException).
     * Post: la palabra pertenece al conjunto con esa frecuencia (reemplaza la anterior).
     */
    void insertar(String palabra, int frecuencia);

    /**
     * Pre: ninguna.
     * Post: no modifica el trie. Devuelve true solo si la palabra completa existe.
     */
    boolean buscar(String palabra);

    /**
     * Pre: ninguna.
     * Post: no modifica el trie. Devuelve la frecuencia de la palabra, o 0 si no existe.
     */
    int frecuencia(String palabra);

    /**
     * Pre: ninguna.
     * Post: si existia, se quita y se podan las ramas sobrantes (true); si no, false.
     */
    boolean eliminar(String palabra);

    /**
     * Pre: ninguna.
     * Post: no modifica el trie. Imprime en orden del alfabeto las palabras con
     * ese prefijo, o un aviso si no hay ninguna.
     */
    void listarPorPrefijo(String prefijo);

    /**
     * Pre: k es 1 o mayor (si no, IllegalArgumentException).
     * Post: no modifica el trie. Devuelve hasta k palabras que empiezan con el
     * prefijo, de mayor a menor frecuencia (en un empate, la que va antes en el
     * alfabeto). El prefijo vacio devuelve las k mas frecuentes de todo el trie.
     */
    String[] sugerir(String prefijo, int k);

    /**
     * Pre: maxDistancia es 0 o mayor y k es 1 o mayor (si no, IllegalArgumentException).
     * Post: no modifica el trie. Devuelve hasta k palabras cuya distancia de edicion
     * (insertar, borrar o cambiar una letra) a la dada es menor o igual a maxDistancia,
     * de menor a mayor distancia y, a igual distancia, de mayor a menor frecuencia.
     */
    String[] corregir(String palabra, int maxDistancia, int k);

    /** Cantidad de palabras que hay en el conjunto. */
    int totalPalabras();
}
