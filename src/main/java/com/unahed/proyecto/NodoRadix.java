package com.unahed.proyecto;

class NodoRadix {
    static final NodoRadix[] SIN_HIJOS = new NodoRadix[0];

    String etiqueta;
    boolean esFin = false;
    int frecuencia = 0;
    int maxFrecuencia = 0;   
    NodoRadix[] hijos = SIN_HIJOS;  
    NodoRadix(String etiqueta) {
        this.etiqueta = etiqueta;
    }
}
