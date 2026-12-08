package com.unahed.proyecto;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.awt.Desktop;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.PrintStream;
import java.io.StringReader;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/**
 * Interfaz web del proyecto. Es un servidor local (solo atiende a este equipo) que
 * entrega la pagina de la carpeta resources/web y una pequena API en JSON.
 * Toda la logica (trie, autocompletado, corrector, benchmark) sigue en Java:
 * la pagina solo pide resultados y los muestra.
 *
 * Para correrlo: java -cp target/classes com.unahed.proyecto.ServidorWeb [puerto]
 * y abrir http://localhost:8080
 *
 * Defensas: solo escucha en 127.0.0.1, rechaza peticiones cuyo encabezado Host no sea
 * el de este equipo (evita ataques de DNS rebinding) y exige un encabezado propio en
 * las peticiones que modifican datos (una pagina de otro sitio no puede enviarlo).
 */
public class ServidorWeb {

    static final int PUERTO_POR_DEFECTO = 8080;
    static final String SOLO_LETRAS =
            "Use solo letras del alfabeto espanol (a-z, enie y vocales con tilde), sin espacios ni numeros.";
    static final String CABECERA_PROPIA = "X-TrieSearch";

    private static final String FUENTE_INCLUIDA = "Diccionario incluido (FrequencyWords, 100 000 palabras)";
    private static final int MAX_BYTES_ARCHIVO = 25_000_000;
    private static final int MAX_LARGO_TEXTO = 100;

    private static final Map<String, String> ARCHIVOS = Map.of(
            "/index.html", "text/html",
            "/app.js", "application/javascript",
            "/estilos.css", "text/css",
            "/bootstrap.min.css", "text/css");
    private static final Set<String> RUTAS_GET = Set.of(
            "/api/buscar", "/api/diccionario", "/api/estadisticas", "/api/recorrido", "/api/benchmark");
    private static final Set<String> RUTAS_POST = Set.of(
            "/api/insertar", "/api/eliminar", "/api/importar", "/api/restaurar", "/api/benchmark");

    /** Error que se responde con un codigo HTTP concreto. */
    private static final class ErrorHttp extends RuntimeException {
        private static final long serialVersionUID = 1L;
        final int codigo;

        ErrorHttp(int codigo, String mensaje) {
            super(mensaje);
            this.codigo = codigo;
        }
    }

    private Diccionario base;   // el diccionario cargado; es el que usa la medicion de rendimiento
    private MotorBusqueda motor;
    private String fuente;
    private int puerto;
    private volatile String estadoMedicion = "ninguna";   // ninguna, midiendo, lista o error
    private volatile String resultadoMedicion = "";

    /** Servidor con el diccionario incluido en el proyecto. */
    public ServidorWeb() throws IOException {
        this(Diccionario.cargarRecurso(), FUENTE_INCLUIDA);
    }

    ServidorWeb(Diccionario diccionario, String fuente) {
        cargar(diccionario, fuente);
    }

    private void cargar(Diccionario diccionario, String origen) {
        Trie trie = new Trie();
        diccionario.cargarEn(trie);
        base = diccionario;
        motor = new MotorBusqueda(trie);
        fuente = origen;
    }

    public static void main(String[] args) {
        try {
            int puerto = args.length == 0 ? PUERTO_POR_DEFECTO : Integer.parseInt(args[0]);
            HttpServer servidor = new ServidorWeb().iniciar(puerto);
            String direccion = "http://localhost:" + servidor.getAddress().getPort();
            System.out.println("TrieSearch listo en " + direccion + " (Ctrl+C para cerrar)");
            abrirNavegador(direccion);
        } catch (IOException | NumberFormatException e) {
            System.err.println("No se pudo iniciar el servidor: " + e.getMessage());
        }
    }

    private static void abrirNavegador(String direccion) {
        try {
            if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
                Desktop.getDesktop().browse(URI.create(direccion));
            }
        } catch (IOException | RuntimeException e) {
            // si no se puede abrir el navegador, basta con escribir la direccion a mano
        }
    }

    /** Arranca el servidor en el puerto dado (0 elige uno libre) y devuelve el servidor para poder detenerlo. */
    public HttpServer iniciar(int puertoSolicitado) throws IOException {
        InetAddress local = InetAddress.getByAddress(new byte[] {127, 0, 0, 1});
        HttpServer servidor = HttpServer.create(new InetSocketAddress(local, puertoSolicitado), 0);
        puerto = servidor.getAddress().getPort();
        servidor.createContext("/api/", this::api);
        servidor.createContext("/", this::archivo);
        servidor.start();
        return servidor;
    }

    // ---------- paginas y archivos ----------

    private void archivo(HttpExchange e) throws IOException {
        try {
            comprobarHost(e);
            if (!e.getRequestMethod().equals("GET")) {
                throw new ErrorHttp(405, "Metodo no permitido");
            }
            String ruta = e.getRequestURI().getPath();
            if (ruta.equals("/")) {
                ruta = "/index.html";
            }
            String tipo = ARCHIVOS.get(ruta);
            if (tipo == null) {
                throw new ErrorHttp(404, "No encontrado");
            }
            try (InputStream entrada = getClass().getResourceAsStream("/web" + ruta)) {
                if (entrada == null) {
                    throw new ErrorHttp(404, "No encontrado");
                }
                enviar(e, 200, tipo, entrada.readAllBytes());
            }
        } catch (ErrorHttp error) {
            enviar(e, error.codigo, "text/plain", error.getMessage().getBytes(StandardCharsets.UTF_8));
        }
    }

    // ---------- API ----------

    private synchronized void api(HttpExchange e) throws IOException {
        try {
            comprobarHost(e);
            String ruta = e.getRequestURI().getPath();
            String metodo = e.getRequestMethod();
            boolean admiteGet = RUTAS_GET.contains(ruta);
            boolean admitePost = RUTAS_POST.contains(ruta);
            if (!admiteGet && !admitePost) {
                throw new ErrorHttp(404, "Ruta desconocida");
            }
            if (!(metodo.equals("GET") && admiteGet) && !(metodo.equals("POST") && admitePost)) {
                throw new ErrorHttp(405, "Metodo no permitido");
            }
            if (metodo.equals("POST") && !"1".equals(e.getRequestHeaders().getFirst(CABECERA_PROPIA))) {
                throw new ErrorHttp(403, "Falta el encabezado " + CABECERA_PROPIA);
            }
            Map<String, String> p = parametros(e.getRequestURI().getRawQuery());
            String cuerpo = switch (ruta) {
                case "/api/buscar" -> buscar(p);
                case "/api/diccionario" -> diccionario(p);
                case "/api/estadisticas" -> estadisticas();
                case "/api/recorrido" -> recorrido(p);
                case "/api/insertar" -> insertar(p);
                case "/api/eliminar" -> eliminar(p);
                case "/api/importar" -> importar(e);
                case "/api/restaurar" -> restaurar();
                default -> metodo.equals("POST") ? iniciarMedicion() : medicion();
            };
            responder(e, 200, cuerpo);
        } catch (ErrorHttp error) {
            responder(e, error.codigo, "{\"error\":" + json(error.getMessage()) + "}");
        } catch (IllegalArgumentException error) {
            responder(e, 400, "{\"error\":" + json(error.getMessage()) + "}");
        } catch (RuntimeException error) {
            error.printStackTrace();
            responder(e, 500, "{\"error\":\"Error interno\"}");
        }
    }

    private String buscar(Map<String, String> p) {
        String texto = consulta(p);
        int k = entero(p, "k", 5, 1, 100);
        Trie trie = motor.trie();
        boolean existe = !texto.isEmpty() && trie.buscar(texto);

        StringBuilder sb = new StringBuilder("{");
        sb.append("\"consulta\":").append(json(texto));
        sb.append(",\"exacta\":").append(existe);
        sb.append(",\"frecuencia\":").append(existe ? trie.frecuencia(texto) : 0);
        sb.append(",\"sugerencias\":[");
        String[] sugerencias = motor.autocompletar(texto, k);
        for (int i = 0; i < sugerencias.length; i++) {
            sb.append(i > 0 ? "," : "").append(palabra(sugerencias[i], trie.frecuencia(sugerencias[i]), -1));
        }
        sb.append("],\"correcciones\":[");
        String[] correcciones = existe ? new String[0] : motor.corregir(texto, k);
        for (int i = 0; i < correcciones.length; i++) {
            int distancia = MotorBusqueda.distanciaEdicion(texto, correcciones[i]);
            sb.append(i > 0 ? "," : "").append(palabra(correcciones[i], trie.frecuencia(correcciones[i]), distancia));
        }
        return sb.append("]}").toString();
    }

    private String diccionario(Map<String, String> p) {
        String prefijo = consulta(p);
        int k = entero(p, "k", 100, 1, 200);
        Trie trie = motor.trie();
        StringBuilder sb = new StringBuilder("{\"total\":").append(trie.totalPalabras()).append(",\"palabras\":[");
        String[] palabras = trie.sugerir(prefijo, k);
        for (int i = 0; i < palabras.length; i++) {
            sb.append(i > 0 ? "," : "").append(palabra(palabras[i], trie.frecuencia(palabras[i]), -1));
        }
        return sb.append("]}").toString();
    }

    private String estadisticas() {
        Trie trie = motor.trie();
        return "{\"palabras\":" + trie.totalPalabras() + ",\"nodos\":" + trie.totalNodos()
                + ",\"fuente\":" + json(fuente) + "}";
    }

    private String recorrido(Map<String, String> p) {
        String texto = consulta(p);
        Trie trie = motor.trie();
        int encontradas = trie.letrasEncontradas(texto);
        boolean completo = encontradas == texto.length();
        boolean finDePalabra = completo && !texto.isEmpty() && trie.buscar(texto);

        StringBuilder sb = new StringBuilder("{\"letras\":[");
        for (int i = 0; i < texto.length(); i++) {
            sb.append(i > 0 ? "," : "").append("{\"letra\":").append(json(String.valueOf(texto.charAt(i))))
                    .append(",\"existe\":").append(i < encontradas).append('}');
        }
        sb.append("],\"completo\":").append(completo);
        sb.append(",\"finDePalabra\":").append(finDePalabra);
        sb.append(",\"frecuencia\":").append(finDePalabra ? trie.frecuencia(texto) : 0);
        sb.append(",\"siguientes\":").append(json(completo ? trie.letrasSiguientes(texto) : ""));
        return sb.append('}').toString();
    }

    private String insertar(Map<String, String> p) {
        String texto = consulta(p);
        if (texto.isEmpty()) {
            throw new IllegalArgumentException("Escriba una palabra.");
        }
        int frecuencia = entero(p, "f", 1, 1, Integer.MAX_VALUE);
        motor.trie().insertar(texto, frecuencia);
        return "{\"ok\":true,\"palabra\":" + json(texto) + ",\"frecuencia\":" + frecuencia + "}";
    }

    private String eliminar(Map<String, String> p) {
        String texto = consulta(p);
        if (texto.isEmpty()) {
            throw new IllegalArgumentException("Escriba una palabra.");
        }
        return "{\"ok\":" + motor.trie().eliminar(texto) + "}";
    }

    private String importar(HttpExchange e) throws IOException {
        byte[] bytes = e.getRequestBody().readNBytes(MAX_BYTES_ARCHIVO + 1);
        if (bytes.length > MAX_BYTES_ARCHIVO) {
            throw new ErrorHttp(413, "El archivo supera los 25 MB.");
        }
        Diccionario nuevo = Diccionario.leer(new StringReader(new String(bytes, StandardCharsets.UTF_8)));
        if (nuevo.tamano() == 0) {
            throw new IllegalArgumentException("El archivo no tiene palabras validas: use lineas 'palabra frecuencia'.");
        }
        cargar(nuevo, "Archivo importado");
        return "{\"palabras\":" + motor.trie().totalPalabras() + "}";
    }

    private String restaurar() throws IOException {
        cargar(Diccionario.cargarRecurso(), FUENTE_INCLUIDA);
        return "{\"palabras\":" + motor.trie().totalPalabras() + "}";
    }

    // ---------- medicion de rendimiento (se hace en un hilo aparte porque tarda) ----------

    private String iniciarMedicion() {
        if (estadoMedicion.equals("midiendo")) {
            throw new ErrorHttp(409, "Ya hay una medicion en curso.");
        }
        Diccionario diccionario = base;
        estadoMedicion = "midiendo";
        resultadoMedicion = "";
        Thread hilo = new Thread(() -> {
            ByteArrayOutputStream buffer = new ByteArrayOutputStream();
            try (PrintStream salida = new PrintStream(buffer, true, StandardCharsets.UTF_8)) {
                Benchmark.ejecutar(diccionario, salida);
                resultadoMedicion = buffer.toString(StandardCharsets.UTF_8);
                estadoMedicion = "lista";
            } catch (RuntimeException | OutOfMemoryError error) {
                resultadoMedicion = "No se pudo medir: " + error.getMessage();
                estadoMedicion = "error";
            }
        }, "medicion-rendimiento");
        hilo.setDaemon(true);
        hilo.start();
        return medicion();
    }

    private String medicion() {
        return "{\"estado\":" + json(estadoMedicion) + ",\"resultado\":" + json(resultadoMedicion) + "}";
    }

    // ---------- ayudas ----------

    /** Texto de la consulta (parametro q) normalizado; puede quedar vacio. Lanza IllegalArgumentException si no es valido. */
    private static String consulta(Map<String, String> p) {
        String crudo = p.getOrDefault("q", "");
        if (crudo.length() > MAX_LARGO_TEXTO) {
            throw new IllegalArgumentException("El texto es demasiado largo (maximo " + MAX_LARGO_TEXTO + " letras).");
        }
        String texto = Alfabeto.normalizar(crudo);
        if (!Alfabeto.esValida(texto)) {
            throw new IllegalArgumentException(SOLO_LETRAS);
        }
        return texto;
    }

    private static int entero(Map<String, String> p, String nombre, int porDefecto, int minimo, int maximo) {
        String valor = p.get(nombre);
        if (valor == null || valor.isBlank()) {
            return porDefecto;
        }
        try {
            int n = Integer.parseInt(valor.trim());
            if (n < minimo || n > maximo) {
                throw new IllegalArgumentException("El valor de " + nombre + " debe estar entre " + minimo + " y " + maximo + ".");
            }
            return n;
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("El valor de " + nombre + " debe ser un numero entero.");
        }
    }

    private void comprobarHost(HttpExchange e) {
        String host = e.getRequestHeaders().getFirst("Host");
        if (host == null || !(host.equals("localhost:" + puerto) || host.equals("127.0.0.1:" + puerto))) {
            throw new ErrorHttp(403, "Host no permitido");
        }
    }

    private static Map<String, String> parametros(String crudo) {
        Map<String, String> parametros = new HashMap<>();
        if (crudo != null && !crudo.isEmpty()) {
            for (String par : crudo.split("&")) {
                String[] partes = par.split("=", 2);
                String nombre = URLDecoder.decode(partes[0], StandardCharsets.UTF_8);
                String valor = partes.length == 2 ? URLDecoder.decode(partes[1], StandardCharsets.UTF_8) : "";
                parametros.put(nombre, valor);
            }
        }
        return parametros;
    }

    /** Un objeto JSON de palabra; la distancia solo se incluye si es 0 o mayor. */
    private static String palabra(String palabra, int frecuencia, int distancia) {
        return "{\"palabra\":" + json(palabra) + ",\"frecuencia\":" + frecuencia
                + (distancia >= 0 ? ",\"distancia\":" + distancia : "") + "}";
    }

    /** Texto como cadena JSON, con sus comillas y caracteres especiales escapados. */
    static String json(String texto) {
        StringBuilder sb = new StringBuilder("\"");
        for (int i = 0; i < texto.length(); i++) {
            char c = texto.charAt(i);
            switch (c) {
                case '"' -> sb.append("\\\"");
                case '\\' -> sb.append("\\\\");
                case '\n' -> sb.append("\\n");
                case '\r' -> sb.append("\\r");
                case '\t' -> sb.append("\\t");
                default -> {
                    if (c < 32) {
                        sb.append(String.format("\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
                }
            }
        }
        return sb.append('"').toString();
    }

    private static void responder(HttpExchange e, int codigo, String json) throws IOException {
        enviar(e, codigo, "application/json", json.getBytes(StandardCharsets.UTF_8));
    }

    private static void enviar(HttpExchange e, int codigo, String tipo, byte[] bytes) throws IOException {
        e.getResponseHeaders().set("Content-Type", tipo + "; charset=UTF-8");
        e.getResponseHeaders().set("Cache-Control", "no-store");
        e.getResponseHeaders().set("X-Content-Type-Options", "nosniff");
        e.getResponseHeaders().set("Content-Security-Policy", "default-src 'self'; img-src 'self' data:; frame-ancestors 'none'");
        e.sendResponseHeaders(codigo, bytes.length);
        try (OutputStream salida = e.getResponseBody()) {
            salida.write(bytes);
        }
    }
}
