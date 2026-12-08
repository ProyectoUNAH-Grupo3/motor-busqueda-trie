# TrieSearch

Motor de búsqueda predictiva y corrector ortográfico en español, construido sobre un **Trie propio** y comparado con una variante comprimida (**Radix Tree**), `ArrayList` y `TreeMap`.

Proyecto final de **ISC-211 Estructuras de Datos**, Universidad Nacional Autónoma de Honduras (UNAH) · Grupo 3 · Catedratico: Ing. José Enrique Ávila · Diciembre de 2026.

| Integrantes |
|---|
| Natalia Nicolle Duarte Padilla |
| Acxel Fabricio Canales Caceres |
| Dayanna Mariet Lagos Andino |
| Jorge Luis Rodriguez Mejia |

## Qué hace

- **Trie propio** para el alfabeto del español: a–z, ñ, vocales con tilde y ü (33 símbolos). Cada nodo tiene un arreglo de 33 hijos; el núcleo no usa `HashMap`, `TreeMap` ni otras colecciones de Java para guardar las palabras.
- **Operaciones del TDA:** insertar (con frecuencia de uso), buscar, eliminar con poda de ramas y listar por prefijo.
- **Autocompletado top-k:** las k palabras más frecuentes con un prefijo. Cada nodo guarda la mayor frecuencia de su subárbol, así se saltan las ramas que no pueden entrar entre las k mejores.
- **Corrector ortográfico:** palabras a distancia de Levenshtein 2 o menos, calculando una fila de la tabla por cada letra mientras se baja por el Trie, con poda.
- **Radix Tree propio** y una comparación de tiempo y memoria contra `ArrayList` y `TreeMap`.
- **Diccionario real** de 100,000 palabras con su frecuencia.
- **Interfaz web local** (Bootstrap 5.3.6), además de un menú de consola y una ventana Swing.

## Requisitos

- JDK 21
- Maven 3.9 o superior

## Cómo ejecutarlo

### Aplicación web

```bash
mvn compile
java -cp target/classes com.unahed.proyecto.ServidorWeb
```

Se abre `http://localhost:8080`; si el navegador no se abre solo, se entra a esa dirección. Para usar otro puerto: `java -cp target/classes com.unahed.proyecto.ServidorWeb 9000`. Se cierra con Ctrl+C.

La página tiene cuatro paneles:

| Panel | Qué hace |
|---|---|
| Buscador | Sugerencias con cada tecla, ordenadas por frecuencia; si nada empieza con lo escrito, muestra correcciones con su distancia |
| Diccionario | Palabras más frecuentes con filtro por prefijo; agregar, eliminar, importar un archivo propio y restaurar el diccionario incluido |
| Recorrido | El camino del Trie letra por letra, si llega a fin de palabra y qué letras pueden seguir |
| Rendimiento | Ejecuta la comparación contra `ArrayList` y `TreeMap` (unos 20 segundos) |

<!-- Agregar aquí una captura de la interfaz: ![Buscador](docs/buscador.png) -->

### Pruebas

```bash
mvn clean test
```

185 pruebas unitarias JUnit 5 (patrón Arrange-Act-Assert), una clase de prueba por cada clase del proyecto. Última ejecución registrada: 185/185 exitosas, BUILD SUCCESS (5 de diciembre de 2026).

### Consola, Swing y benchmark

```bash
java -cp target/classes com.unahed.proyecto.Proyecto                 # menú de consola
java -cp target/classes com.unahed.proyecto.VentanaAutocompletado    # ventana Swing
java -cp target/classes com.unahed.proyecto.Benchmark                # comparación de rendimiento
```

En la consola, la opción 7 carga las 100,000 palabras del diccionario.

## Resultados

Con 100,000 palabras (Java 21, 4 procesadores, promedio de 5 repeticiones tras una de calentamiento):

| Medición | Trie | Comparación |
|---|---|---|
| Autocompletar, prefijo de 3 letras | ~20 µs por consulta | `ArrayList`: 12,778–26,441 µs · `TreeMap`: 116–151 µs |
| Corregir, distancia ≤ 2 | 4.3–4.8 ms por consulta | Recorrer `ArrayList`: 68.7–72.8 ms |
| Nodos | 214,644 | Radix Tree: 119,534 (−44 %) |
| Memoria aproximada | 39.5 MB | Radix Tree: 10.9 MB (−72 %) |

Los rangos vienen de dos corridas (panel web y consola). Los tiempos dependen del equipo: conviene volver a ejecutar `Benchmark` en la computadora donde se presente. La corrida de consola está en [`resultados_rendimiento.md`](resultados_rendimiento.md).

## Complejidad

m = largo de la palabra o prefijo · Σ = 33 · V = nodos visitados tras la poda · k = resultados.

| Operación | Tiempo |
|---|---|
| `buscar`, `frecuencia` | O(m) |
| `insertar`, `eliminar` | O(Σ·m) = O(m) |
| `sugerir(prefijo, k)` | O(m + Σ·V + R·(k + ℓ)) |
| `corregir(palabra, 2, k)` | O(V·(m + Σ) + R·(k + ℓ)) |
| Memoria del Trie | O(Σ·T), T = nodos |

El análisis completo está en el informe final.

## Estructura

```
src/main/java/com/unahed/proyecto/
  Alfabeto.java              33 letras válidas, su posición y la normalización del texto
  TDATrie.java               interfaz del TDA Trie
  NodoTrie.java, Trie.java   implementación del Trie
  TopK.java                  las k mejores palabras en un arreglo ordenado
  NodoRadix.java, RadixTree.java   variante comprimida
  Diccionario.java           lectura de diccionario_es.txt
  MotorBusqueda.java         une autocompletar y corregir
  ServidorWeb.java           servidor local y servicio JSON
  Proyecto.java              menú de consola
  VentanaAutocompletado.java ventana Swing
  Benchmark.java             comparación de rendimiento
src/main/resources/
  diccionario_es.txt         100,000 palabras con su frecuencia
  web/                       index.html, app.js, estilos.css, bootstrap.min.css
src/test/java/com/unahed/proyecto/
  11 clases de prueba + SalidaCapturada (ayuda para capturar la consola)
herramientas/generar_diccionario.py   cómo se generó el diccionario
```

## Servicio JSON

| Método y ruta | Qué hace |
|---|---|
| `GET /api/buscar?q=texto&k=8` | Sugerencias por prefijo y, si la palabra no existe, correcciones |
| `GET /api/diccionario?q=prefijo&k=50` | Total de palabras y las más frecuentes |
| `GET /api/estadisticas` | Palabras, nodos del Trie y fuente del diccionario |
| `GET /api/recorrido?q=texto` | Camino letra por letra, fin de palabra y letras siguientes |
| `POST /api/insertar?q=palabra&f=frecuencia` | Agrega o cambia la frecuencia |
| `POST /api/eliminar?q=palabra` | Elimina una palabra |
| `POST /api/importar` | Reemplaza el diccionario con el archivo enviado |
| `POST /api/restaurar` | Vuelve al diccionario incluido |
| `POST /api/benchmark`, `GET /api/benchmark` | Inicia la medición y consulta su estado |

**Seguridad:** el servidor solo escucha en 127.0.0.1, valida el encabezado `Host`, exige `X-TrieSearch: 1` en las peticiones POST, entrega solo los cuatro archivos de la página, envía cabeceras de seguridad y limita el texto (solo letras del alfabeto, hasta 100 caracteres, k entre 1 y 100) y los archivos importados (25 MB).

## Licencias y créditos

- **Diccionario:** derivado de [FrequencyWords](https://github.com/hermitdave/FrequencyWords) de Hermit Dave (lista `content/2018/es/es_full.txt`, basada en subtítulos de OpenSubtitles), licencia [CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/). Detalles y cambios en [`LICENCIA_DICCIONARIO.txt`](LICENCIA_DICCIONARIO.txt). Como viene de subtítulos, incluye algunos nombres propios y errores frecuentes; no es un diccionario revisado por la RAE.
- **Bootstrap 5.3.6:** licencia MIT.

## Uso de inteligencia artificial

El uso de herramientas de IA está documentado en la bitácora de IA del informe final.
