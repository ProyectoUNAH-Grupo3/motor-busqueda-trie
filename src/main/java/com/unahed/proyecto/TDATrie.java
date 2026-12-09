package com.unahed.proyecto;

public interface TDATrie {
    void insertar(String palabra);
    void insertar(String palabra, int frecuencia);
    boolean buscar(String palabra);
    int frecuencia(String palabra);
    boolean eliminar(String palabra);
    void listarPorPrefijo(String prefijo);
    String[] sugerir(String prefijo, int k);
    String[] corregir(String palabra, int maxDistancia, int k);
    int totalPalabras();
}
