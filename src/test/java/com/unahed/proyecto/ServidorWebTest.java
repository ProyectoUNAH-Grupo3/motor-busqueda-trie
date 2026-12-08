package com.unahed.proyecto;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sun.net.httpserver.HttpServer;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.StringReader;
import java.net.Socket;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Pruebas del servidor web: se arranca de verdad en un puerto libre y se le hacen peticiones HTTP. */
class ServidorWebTest {

    private record Respuesta(int codigo, String cuerpo, String tipo, HttpResponse<String> http) {
    }

    private HttpServer servidor;
    private String base;
    private final HttpClient cliente = HttpClient.newHttpClient();

    @BeforeEach
    void arrancar() throws IOException {
        Diccionario pequeno = Diccionario.leer(new StringReader(
                "perro 90\ncasa 50\ncama 30\ncasco 20\nni\u00f1o 10\n"));
        servidor = new ServidorWeb(pequeno, "Prueba").iniciar(0);
        base = "http://127.0.0.1:" + servidor.getAddress().getPort();
    }

    @AfterEach
    void detener() {
        servidor.stop(0);
    }

    // ---------- ayudas ----------

    private Respuesta get(String ruta) throws Exception {
        HttpResponse<String> r = cliente.send(HttpRequest.newBuilder(URI.create(base + ruta)).build(),
                HttpResponse.BodyHandlers.ofString());
        return new Respuesta(r.statusCode(), r.body(), r.headers().firstValue("Content-Type").orElse(""), r);
    }

    private Respuesta post(String ruta, String cuerpo, boolean conCabecera) throws Exception {
        HttpRequest.Builder peticion = HttpRequest.newBuilder(URI.create(base + ruta))
                .POST(HttpRequest.BodyPublishers.ofString(cuerpo, StandardCharsets.UTF_8));
        if (conCabecera) {
            peticion.header(ServidorWeb.CABECERA_PROPIA, "1");
        }
        HttpResponse<String> r = cliente.send(peticion.build(), HttpResponse.BodyHandlers.ofString());
        return new Respuesta(r.statusCode(), r.body(), r.headers().firstValue("Content-Type").orElse(""), r);
    }

    private Respuesta post(String ruta) throws Exception {
        return post(ruta, "", true);
    }

    private static String codificar(String texto) {
        return URLEncoder.encode(texto, StandardCharsets.UTF_8);
    }

    // ---------- pagina y archivos ----------

    @Test
    @DisplayName("La pagina principal se entrega con sus cuatro paneles")
    void paginaPrincipal() throws Exception {
        Respuesta r = get("/");

        assertEquals(200, r.codigo());
        assertTrue(r.tipo().startsWith("text/html"));
        for (String panel : new String[] {"id=\"buscador\"", "id=\"diccionario\"", "id=\"recorrido\"", "id=\"rendimiento\""}) {
            assertTrue(r.cuerpo().contains(panel), panel);
        }
    }

    @Test
    @DisplayName("El script, el estilo y Bootstrap se entregan desde el propio servidor (sin Internet)")
    void archivosEstaticos() throws Exception {
        assertTrue(get("/app.js").tipo().startsWith("application/javascript"));
        assertTrue(get("/estilos.css").tipo().startsWith("text/css"));
        Respuesta bootstrap = get("/bootstrap.min.css");
        assertEquals(200, bootstrap.codigo());
        assertTrue(bootstrap.cuerpo().contains("Bootstrap  v5.3.6"));
        assertFalse(get("/").cuerpo().contains("http://"), "la pagina no debe pedir nada a otros sitios");
        assertFalse(get("/").cuerpo().contains("https://"), "la pagina no debe pedir nada a otros sitios");
    }

    @Test
    @DisplayName("Los demas archivos del proyecto no se pueden pedir")
    void archivosNoPermitidos() throws Exception {
        assertEquals(404, get("/diccionario_es.txt").codigo());
        assertEquals(404, get("/com/unahed/proyecto/Trie.class").codigo());
        assertEquals(404, get("/web/index.html").codigo());
        assertEquals(404, get("/..%2f..%2fpom.xml").codigo());
    }

    @Test
    @DisplayName("Todas las respuestas llevan las cabeceras de seguridad")
    void cabecerasDeSeguridad() throws Exception {
        for (String ruta : new String[] {"/", "/api/estadisticas", "/noexiste"}) {
            Respuesta r = get(ruta);

            assertEquals("nosniff", r.http().headers().firstValue("X-Content-Type-Options").orElse(""), ruta);
            assertEquals("no-store", r.http().headers().firstValue("Cache-Control").orElse(""), ruta);
            assertTrue(r.http().headers().firstValue("Content-Security-Policy").orElse("").contains("default-src 'self'"), ruta);
        }
    }

    // ---------- buscar ----------

    @Test
    @DisplayName("buscar autocompleta con las palabras mas frecuentes primero")
    void buscarAutocompleta() throws Exception {
        Respuesta r = get("/api/buscar?q=ca&k=5");

        assertEquals(200, r.codigo());
        assertTrue(r.tipo().startsWith("application/json"));
        int casa = r.cuerpo().indexOf("\"palabra\":\"casa\"");
        int cama = r.cuerpo().indexOf("\"palabra\":\"cama\"");
        int casco = r.cuerpo().indexOf("\"palabra\":\"casco\"");
        assertTrue(casa >= 0 && casa < cama && cama < casco, r.cuerpo());
        assertTrue(r.cuerpo().contains("\"frecuencia\":50"));
        assertTrue(r.cuerpo().contains("\"exacta\":false"));
    }

    @Test
    @DisplayName("buscar respeta el limite k")
    void buscarRespetaK() throws Exception {
        Respuesta r = get("/api/buscar?q=ca&k=1");

        assertTrue(r.cuerpo().contains("\"palabra\":\"casa\""));
        assertFalse(r.cuerpo().contains("\"palabra\":\"cama\""));
    }

    @Test
    @DisplayName("buscar corrige una palabra que no existe e indica la distancia")
    void buscarCorrige() throws Exception {
        Respuesta r = get("/api/buscar?q=cesa&k=3");

        assertEquals(200, r.codigo());
        assertTrue(r.cuerpo().contains("\"exacta\":false"));
        assertTrue(r.cuerpo().contains("{\"palabra\":\"casa\",\"frecuencia\":50,\"distancia\":1}"), r.cuerpo());
        assertTrue(r.cuerpo().contains("\"sugerencias\":[]"));
    }

    @Test
    @DisplayName("buscar con una palabra que existe la marca como exacta y no propone correcciones")
    void buscarExacta() throws Exception {
        Respuesta r = get("/api/buscar?q=casa");

        assertTrue(r.cuerpo().contains("\"exacta\":true"));
        assertTrue(r.cuerpo().contains("\"frecuencia\":50,\"sugerencias\""));
        assertTrue(r.cuerpo().contains("\"correcciones\":[]"));
    }

    @Test
    @DisplayName("buscar pasa a minusculas y quita espacios de los extremos")
    void buscarNormaliza() throws Exception {
        Respuesta r = get("/api/buscar?q=" + codificar("  CASA  "));

        assertTrue(r.cuerpo().contains("\"consulta\":\"casa\""));
        assertTrue(r.cuerpo().contains("\"exacta\":true"));
    }

    @Test
    @DisplayName("buscar entiende la enie y las tildes que llegan codificadas en la direccion")
    void buscarEspanol() throws Exception {
        Respuesta r = get("/api/buscar?q=" + codificar("ni\u00f1"));

        assertTrue(r.cuerpo().contains("\"palabra\":\"ni\u00f1o\""), r.cuerpo());
    }

    @Test
    @DisplayName("buscar con texto vacio responde listas vacias")
    void buscarVacio() throws Exception {
        Respuesta r = get("/api/buscar?q=");

        assertEquals(200, r.codigo());
        assertTrue(r.cuerpo().contains("\"sugerencias\":[]"));
        assertTrue(r.cuerpo().contains("\"correcciones\":[]"));
    }

    @Test
    @DisplayName("buscar rechaza caracteres no validos, k fuera de rango, k no numerico y texto muy largo")
    void buscarInvalido() throws Exception {
        Respuesta espacio = get("/api/buscar?q=" + codificar("buen dia"));
        assertEquals(400, espacio.codigo());
        assertTrue(espacio.cuerpo().contains(ServidorWeb.SOLO_LETRAS));

        assertEquals(400, get("/api/buscar?q=abc1").codigo());
        assertEquals(400, get("/api/buscar?q=ca&k=0").codigo());
        assertEquals(400, get("/api/buscar?q=ca&k=101").codigo());
        assertEquals(400, get("/api/buscar?q=ca&k=mucho").codigo());
        assertEquals(400, get("/api/buscar?q=" + "a".repeat(101)).codigo());
        assertEquals(200, get("/api/buscar?q=" + "a".repeat(100)).codigo());
    }

    // ---------- diccionario, estadisticas y recorrido ----------

    @Test
    @DisplayName("diccionario lista por frecuencia, filtra por prefijo e informa el total")
    void diccionario() throws Exception {
        Respuesta todo = get("/api/diccionario");
        Respuesta filtrado = get("/api/diccionario?q=ca&k=2");

        assertTrue(todo.cuerpo().startsWith("{\"total\":5,"));
        assertTrue(todo.cuerpo().indexOf("perro") < todo.cuerpo().indexOf("casa"));
        assertFalse(filtrado.cuerpo().contains("perro"));
        assertTrue(filtrado.cuerpo().contains("casa") && filtrado.cuerpo().contains("cama"));
        assertFalse(filtrado.cuerpo().contains("casco"));
        assertEquals(400, get("/api/diccionario?k=201").codigo());
    }

    @Test
    @DisplayName("estadisticas informa palabras, nodos y la fuente del diccionario")
    void estadisticas() throws Exception {
        Respuesta r = get("/api/estadisticas");

        assertTrue(r.cuerpo().contains("\"palabras\":5"));
        assertTrue(r.cuerpo().contains("\"fuente\":\"Prueba\""));
        assertTrue(r.cuerpo().matches(".*\"nodos\":\\d+.*"));
    }

    @Test
    @DisplayName("recorrido muestra el camino de una palabra, su fin y las letras que pueden seguir")
    void recorrido() throws Exception {
        Respuesta palabra = get("/api/recorrido?q=casa");
        Respuesta prefijo = get("/api/recorrido?q=ca");

        assertTrue(palabra.cuerpo().contains("{\"letra\":\"c\",\"existe\":true},{\"letra\":\"a\",\"existe\":true}"));
        assertTrue(palabra.cuerpo().contains("\"completo\":true,\"finDePalabra\":true,\"frecuencia\":50"));
        assertTrue(prefijo.cuerpo().contains("\"finDePalabra\":false"));
        assertTrue(prefijo.cuerpo().contains("\"siguientes\":\"ms\""), prefijo.cuerpo());
    }

    @Test
    @DisplayName("recorrido se detiene en la primera letra que no tiene rama")
    void recorridoSeDetiene() throws Exception {
        Respuesta r = get("/api/recorrido?q=casx");

        assertTrue(r.cuerpo().contains("{\"letra\":\"s\",\"existe\":true},{\"letra\":\"x\",\"existe\":false}"));
        assertTrue(r.cuerpo().contains("\"completo\":false,\"finDePalabra\":false"));
        assertTrue(r.cuerpo().contains("\"siguientes\":\"\""));
    }

    // ---------- insertar, eliminar, importar, restaurar ----------

    @Test
    @DisplayName("insertar agrega una palabra nueva y cambia la frecuencia de una existente")
    void insertar() throws Exception {
        Respuesta nueva = post("/api/insertar?q=luna&f=77");
        Respuesta cambio = post("/api/insertar?q=casa&f=5");

        assertEquals(200, nueva.codigo());
        assertTrue(nueva.cuerpo().contains("\"ok\":true"));
        assertTrue(get("/api/buscar?q=luna").cuerpo().contains("\"frecuencia\":77"));
        assertEquals(200, cambio.codigo());
        assertTrue(get("/api/buscar?q=casa").cuerpo().contains("\"frecuencia\":5"));
        assertTrue(get("/api/estadisticas").cuerpo().contains("\"palabras\":6"));
    }

    @Test
    @DisplayName("insertar rechaza palabra vacia, caracteres no validos y frecuencias no validas")
    void insertarInvalido() throws Exception {
        assertEquals(400, post("/api/insertar?q=&f=3").codigo());
        assertEquals(400, post("/api/insertar?q=" + codificar("dos palabras") + "&f=3").codigo());
        assertEquals(400, post("/api/insertar?q=luna&f=0").codigo());
        assertEquals(400, post("/api/insertar?q=luna&f=-4").codigo());
        assertEquals(400, post("/api/insertar?q=luna&f=abc").codigo());
        assertEquals(400, post("/api/insertar?q=luna&f=99999999999").codigo());
        assertTrue(get("/api/estadisticas").cuerpo().contains("\"palabras\":5"));
    }

    @Test
    @DisplayName("eliminar quita la palabra y avisa si ya no estaba")
    void eliminar() throws Exception {
        assertTrue(post("/api/eliminar?q=casa").cuerpo().contains("\"ok\":true"));
        assertTrue(get("/api/buscar?q=casa").cuerpo().contains("\"exacta\":false"));
        assertTrue(post("/api/eliminar?q=casa").cuerpo().contains("\"ok\":false"));
        assertEquals(400, post("/api/eliminar?q=").codigo());
    }

    @Test
    @DisplayName("Una peticion que modifica datos sin la cabecera propia se rechaza y no cambia nada")
    void escrituraSinCabecera() throws Exception {
        assertEquals(403, post("/api/insertar?q=luna&f=3", "", false).codigo());
        assertEquals(403, post("/api/eliminar?q=casa", "", false).codigo());
        assertEquals(403, post("/api/importar", "hola 5\n", false).codigo());
        assertEquals(403, post("/api/restaurar", "", false).codigo());
        assertEquals(403, post("/api/benchmark", "", false).codigo());

        assertTrue(get("/api/estadisticas").cuerpo().contains("\"palabras\":5"));
        assertTrue(get("/api/buscar?q=casa").cuerpo().contains("\"exacta\":true"));
    }

    @Test
    @DisplayName("importar reemplaza el diccionario con las lineas validas del archivo")
    void importar() throws Exception {
        Respuesta r = post("/api/importar", "\uFEFFhola 50\nmundo,30\nmundial;10\nlinea mala\n123 4\n", true);

        assertEquals(200, r.codigo());
        assertTrue(r.cuerpo().contains("\"palabras\":3"));
        assertTrue(get("/api/estadisticas").cuerpo().contains("\"fuente\":\"Archivo importado\""));
        assertTrue(get("/api/buscar?q=hola").cuerpo().contains("\"exacta\":true"));
        assertTrue(get("/api/buscar?q=perro").cuerpo().contains("\"exacta\":false"));
    }

    @Test
    @DisplayName("importar un archivo sin palabras validas se rechaza y conserva el diccionario")
    void importarSinPalabras() throws Exception {
        Respuesta r = post("/api/importar", "123 4\nsolo texto\n\n", true);

        assertEquals(400, r.codigo());
        assertTrue(get("/api/estadisticas").cuerpo().contains("\"palabras\":5"));
        assertEquals(400, post("/api/importar", "", true).codigo());
    }

    @Test
    @DisplayName("importar rechaza archivos de mas de 25 MB")
    void importarMuyGrande() throws Exception {
        Respuesta r = post("/api/importar", "a 1\n".repeat(6_250_001), true);

        assertEquals(413, r.codigo());
        assertTrue(get("/api/estadisticas").cuerpo().contains("\"palabras\":5"));
    }

    @Test
    @DisplayName("restaurar vuelve a cargar el diccionario incluido en el proyecto")
    void restaurar() throws Exception {
        Respuesta r = post("/api/restaurar");

        assertEquals(200, r.codigo());
        assertTrue(r.cuerpo().contains("\"palabras\":100000"));
        assertTrue(get("/api/estadisticas").cuerpo().contains("100 000 palabras"));
        assertTrue(get("/api/buscar?q=estructur").cuerpo().contains("estructura"));
    }

    // ---------- medicion de rendimiento ----------

    @Test
    @DisplayName("Antes de medir no hay medicion; despues de iniciarla se obtiene el resultado")
    void medicion() throws Exception {
        assertTrue(get("/api/benchmark").cuerpo().contains("\"estado\":\"ninguna\""));

        Respuesta inicio = post("/api/benchmark");
        assertEquals(200, inicio.codigo());

        String cuerpo = inicio.cuerpo();
        for (int intento = 0; intento < 100 && cuerpo.contains("\"estado\":\"midiendo\""); intento++) {
            Thread.sleep(200);
            cuerpo = get("/api/benchmark").cuerpo();
        }
        assertTrue(cuerpo.contains("\"estado\":\"lista\""), cuerpo);
        assertTrue(cuerpo.contains("## Memoria"), cuerpo);
    }

    // ---------- rutas, metodos y host ----------

    @Test
    @DisplayName("Ruta desconocida responde 404 y un metodo equivocado responde 405")
    void rutasYMetodos() throws Exception {
        assertEquals(404, get("/api/nada").codigo());
        assertEquals(405, get("/api/insertar?q=luna").codigo());
        assertEquals(405, post("/api/buscar?q=ca").codigo());
        assertEquals(405, post("/index.html").codigo());
    }

    @Test
    @DisplayName("Una peticion con un Host distinto al de este equipo se rechaza")
    void hostNoPermitido() throws Exception {
        int puerto = servidor.getAddress().getPort();
        for (String host : new String[] {"evil.example", "evil.example:" + puerto, "localhost:1"}) {
            try (Socket socket = new Socket("127.0.0.1", puerto)) {
                socket.getOutputStream().write(("GET /api/estadisticas HTTP/1.1\r\nHost: " + host
                        + "\r\nConnection: close\r\n\r\n").getBytes(StandardCharsets.US_ASCII));
                BufferedReader lector = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));

                assertTrue(lector.readLine().contains("403"), host);
            }
        }
    }

    @Test
    @DisplayName("El servidor solo escucha en la direccion local de este equipo")
    void soloEscuchaEnLocal() {
        assertTrue(servidor.getAddress().getAddress().isLoopbackAddress());
    }

    @Test
    @DisplayName("El host localhost con el puerto del servidor si se acepta")
    void hostLocalhost() throws Exception {
        int puerto = servidor.getAddress().getPort();
        try (Socket socket = new Socket("127.0.0.1", puerto)) {
            socket.getOutputStream().write(("GET /api/estadisticas HTTP/1.1\r\nHost: localhost:" + puerto
                    + "\r\nConnection: close\r\n\r\n").getBytes(StandardCharsets.US_ASCII));
            BufferedReader lector = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));

            assertTrue(lector.readLine().contains("200"));
        }
    }

    // ---------- JSON ----------

    @Test
    @DisplayName("json escapa comillas, barras, saltos de linea y caracteres de control, y deja pasar las tildes")
    void jsonEscapa() {
        assertEquals("\"a\\\"b\"", ServidorWeb.json("a\"b"));
        assertEquals("\"a\\\\b\"", ServidorWeb.json("a\\b"));
        assertEquals("\"l1\\nl2\\r\\t\"", ServidorWeb.json("l1\nl2\r\t"));
        assertEquals("\"\\u0001\"", ServidorWeb.json("\u0001"));
        assertEquals("\"ni\u00f1o \u00e1rbol\"", ServidorWeb.json("ni\u00f1o \u00e1rbol"));
        assertEquals("\"\"", ServidorWeb.json(""));
    }
}
