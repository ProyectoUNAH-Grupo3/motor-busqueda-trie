package com.unahed.proyecto;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Pruebas del funcionamiento de la aplicacion: se simula lo que escribe el usuario. */
class ProyectoTest {

    private static final String SOLO_LETRAS = "Use solo letras del alfabeto espanol";

    private final InputStream entradaOriginal = System.in;

    @AfterEach
    void restaurarEntrada() {
        System.setIn(entradaOriginal);
    }

    /** Ejecuta el menu con las lineas dadas y devuelve todo lo impreso. */
    private String ejecutar(String... lineas) {
        String entrada = String.join("\n", lineas) + "\n";
        System.setIn(new ByteArrayInputStream(entrada.getBytes(StandardCharsets.UTF_8)));
        return String.join("\n", SalidaCapturada.lineas(() -> Proyecto.main(new String[0])));
    }

    private static int contar(String texto, String parte) {
        return texto.split(java.util.regex.Pattern.quote(parte), -1).length - 1;
    }

    @Test
    @DisplayName("Insertar y luego buscar una palabra")
    void insertarYBuscar() {
        String salida = ejecutar("1", "casa", "2", "casa", "0");

        assertTrue(salida.contains("Insertada."));
        assertTrue(salida.contains("Existe."));
    }

    @Test
    @DisplayName("Eliminar una palabra y comprobar que ya no existe")
    void eliminarYBuscar() {
        String salida = ejecutar("1", "casa", "3", "casa", "2", "casa", "0");

        assertTrue(salida.contains("Eliminada."));
        assertTrue(salida.contains("No existe."));
    }

    @Test
    @DisplayName("Eliminar una palabra que no existe")
    void eliminarInexistente() {
        String salida = ejecutar("3", "luna", "0");

        assertTrue(salida.contains("No existia."));
    }

    @Test
    @DisplayName("Mayusculas y espacios sobrantes se normalizan")
    void normalizaEntrada() {
        String salida = ejecutar("1", "  CASA  ", "2", "casa", "0");

        assertTrue(salida.contains("Existe."));
    }

    @Test
    @DisplayName("Listar por prefijo desde el menu")
    void listarPorPrefijo() {
        String salida = ejecutar("1", "casa", "1", "cama", "4", "ca", "0");

        assertTrue(salida.contains("cama\ncasa"));
    }

    @Test
    @DisplayName("Rechaza espacio, numero, guion y otros signos sin cerrarse")
    void rechazaCaracteresNoValidos() {
        for (String invalida : new String[] {"buen dia", "abc1", "ca-", "a.b", "ca\u00e7a"}) {
            String salida = ejecutar("1", invalida, "1", "casa", "2", "casa", "0");

            assertTrue(salida.contains(SOLO_LETRAS), invalida);
            assertTrue(salida.contains("Existe."), invalida);
        }
    }

    @Test
    @DisplayName("Acepta la enie y las tildes")
    void aceptaEspanol() {
        String salida = ejecutar("1", "ni\u00f1o", "1", "cami\u00f3n", "2", "ni\u00f1o", "2", "cami\u00f3n", "2", "camion", "0");

        assertFalse(salida.contains(SOLO_LETRAS));
        assertEquals(2, contar(salida, "Existe."));
        assertTrue(salida.contains("No existe."));
    }

    @Test
    @DisplayName("Autocompletar desde el menu muestra las palabras y su frecuencia")
    void autocompletar() {
        String salida = ejecutar("1", "casa", "1", "cama", "1", "perro", "5", "ca", "0");

        assertTrue(salida.contains("1. cama (frecuencia 1)"));
        assertTrue(salida.contains("2. casa (frecuencia 1)"));
        assertFalse(salida.contains("perro (frecuencia"));
    }

    @Test
    @DisplayName("Autocompletar sin coincidencias avisa")
    void autocompletarSinCoincidencias() {
        String salida = ejecutar("1", "casa", "5", "xyz", "0");

        assertTrue(salida.contains("No hay sugerencias."));
    }

    @Test
    @DisplayName("Corregir desde el menu propone palabras parecidas")
    void corregir() {
        String salida = ejecutar("1", "casa", "6", "cesa", "0");

        assertTrue(salida.contains("1. casa (frecuencia 1)"));
    }

    @Test
    @DisplayName("Corregir una palabra que existe lo indica")
    void corregirExistente() {
        String salida = ejecutar("1", "casa", "6", "casa", "0");

        assertTrue(salida.contains("La palabra existe."));
    }

    @Test
    @DisplayName("Corregir sin palabras parecidas avisa")
    void corregirSinParecidas() {
        String salida = ejecutar("1", "casa", "6", "xyzwv", "0");

        assertTrue(salida.contains("No hay palabras parecidas."));
    }

    @Test
    @DisplayName("Cargar el diccionario llena el trie y luego se puede autocompletar")
    void cargarDiccionario() {
        String salida = ejecutar("7", "5", "estructur", "0");

        assertTrue(salida.contains("Diccionario cargado: 100000 palabras."));
        assertTrue(salida.contains("estructura (frecuencia"));
    }

    @Test
    @DisplayName("Rechaza la palabra vacia")
    void rechazaVacia() {
        String salida = ejecutar("1", "", "0");

        assertTrue(salida.contains(SOLO_LETRAS));
    }

    @Test
    @DisplayName("Una letra en el menu muestra Opcion invalida")
    void letraEnMenu() {
        String salida = ejecutar("a", "0");

        assertTrue(salida.contains("Opcion invalida."));
    }

    @Test
    @DisplayName("Una opcion fuera de rango muestra Opcion invalida")
    void opcionFueraDeRango() {
        String salida = ejecutar("9", "0");

        assertTrue(salida.contains("Opcion invalida."));
    }
}
