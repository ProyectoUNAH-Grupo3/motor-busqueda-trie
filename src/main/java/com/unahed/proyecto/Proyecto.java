package com.unahed.proyecto;

import java.awt.GraphicsEnvironment;
import java.io.Console;
import java.io.IOException;
import java.nio.charset.Charset;
import java.util.Scanner;

/**
 * Aplicacion de consola: operaciones del trie, autocompletado, corrector y
 * acceso a la ventana de sugerencias.
 *
 * @author Acxel Fabricio Canales Caceres, 20241000716
 */
public class Proyecto {

    static final int SUGERENCIAS = 5;
    static final String SOLO_LETRAS =
            "Use solo letras del alfabeto espanol (a-z, enie y vocales con tilde), sin espacios ni numeros.";

    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in, charsetDeEntrada());
        MotorBusqueda motor = new MotorBusqueda();
        Trie trie = motor.trie();
        int opcion;

        do {
            System.out.println("\n1. Insertar  2. Buscar  3. Eliminar  4. Listar por prefijo");
            System.out.println("5. Autocompletar  6. Corregir  7. Cargar diccionario  8. Abrir ventana  0. Salir");
            System.out.print("Opcion: ");
            try {
                opcion = Integer.parseInt(sc.nextLine().trim());
            } catch (NumberFormatException e) {
                opcion = -1;
            }
            if (opcion < 0 || opcion > 8) {
                System.out.println("Opcion invalida.");
            }

            if (opcion == 7) {
                cargarDiccionario(trie);
            } else if (opcion == 8) {
                abrirVentana(motor);
            } else if (opcion >= 1 && opcion <= 6) {
                System.out.print("Palabra/prefijo: ");
                String texto = Alfabeto.normalizar(sc.nextLine());

                // Solo letras del alfabeto. En las opciones 4 y 5 se permite vacio (lista todo)
                if (!Alfabeto.esValida(texto) || (texto.isEmpty() && opcion != 4)) {
                    System.out.println(SOLO_LETRAS);
                    continue;
                }

                if (opcion == 1) {
                    trie.insertar(texto);
                    System.out.println("Insertada.");
                } else if (opcion == 2) {
                    System.out.println(trie.buscar(texto) ? "Existe." : "No existe.");
                } else if (opcion == 3) {
                    System.out.println(trie.eliminar(texto) ? "Eliminada." : "No existia.");
                } else if (opcion == 4) {
                    trie.listarPorPrefijo(texto);
                } else if (opcion == 5) {
                    mostrar(trie, trie.sugerir(texto, SUGERENCIAS), "No hay sugerencias.");
                } else {
                    if (trie.buscar(texto)) {
                        System.out.println("La palabra existe.");
                    }
                    mostrar(trie, motor.corregir(texto, SUGERENCIAS), "No hay palabras parecidas.");
                }
            }
        } while (opcion != 0);
    }

    private static void mostrar(Trie trie, String[] palabras, String sinResultados) {
        if (palabras.length == 0) {
            System.out.println(sinResultados);
            return;
        }
        for (int i = 0; i < palabras.length; i++) {
            System.out.println((i + 1) + ". " + palabras[i] + " (frecuencia " + trie.frecuencia(palabras[i]) + ")");
        }
    }

    private static void cargarDiccionario(Trie trie) {
        try {
            Diccionario d = Diccionario.cargarRecurso();
            d.cargarEn(trie);
            System.out.println("Diccionario cargado: " + trie.totalPalabras() + " palabras.");
        } catch (IOException e) {
            System.out.println("No se pudo cargar el diccionario: " + e.getMessage());
        }
    }

    private static void abrirVentana(MotorBusqueda motor) {
        if (GraphicsEnvironment.isHeadless()) {
            System.out.println("Este equipo no tiene pantalla para abrir la ventana.");
            return;
        }
        if (motor.trie().totalPalabras() == 0) {
            cargarDiccionario(motor.trie());
        }
        VentanaAutocompletado.abrir(motor, "");
        System.out.println("Ventana abierta. Puede seguir usando el menu.");
    }

    /** En una consola real se usa su codificacion (por ejemplo, en Windows) para leer bien la enie y las tildes. */
    private static Charset charsetDeEntrada() {
        Console consola = System.console();
        return consola != null ? consola.charset() : Charset.defaultCharset();
    }
}
