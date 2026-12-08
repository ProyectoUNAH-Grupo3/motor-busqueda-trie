# Resultados de rendimiento

Java 21.0.13.1, 4 procesadores. Diccionario: 100000 palabras. k = 5.
Cada tiempo es el promedio de 5 repeticiones despues de una de calentamiento.

## Construccion

| Palabras | Trie (ms) | Radix (ms) | ArrayList (ms) | TreeMap (ms) |
|---:|---:|---:|---:|---:|
| 1,000 | 5.3 | 85.3 | 2.2 | 19.7 |
| 10,000 | 40.1 | 35.4 | 2.8 | 21.3 |
| 100,000 | 579.4 | 451.2 | 1.8 | 285.0 |

## Autocompletado: tiempo por consulta (top 5 por frecuencia)

| Palabras | Largo del prefijo | Trie (us) | Radix (us) | ArrayList (us) | TreeMap (us) |
|---:|---:|---:|---:|---:|---:|
| 1,000 | 2 | 12.7 | 31.9 | 47.2 | 36.9 |
| 1,000 | 3 | 4.0 | 3.0 | 26.1 | 26.9 |
| 1,000 | 4 | 2.8 | 7.4 | 37.1 | 6.6 |
| 10,000 | 2 | 64.0 | 37.0 | 738.8 | 96.0 |
| 10,000 | 3 | 7.7 | 7.7 | 334.2 | 25.9 |
| 10,000 | 4 | 6.9 | 3.0 | 289.3 | 2.9 |
| 100,000 | 2 | 32.9 | 23.1 | 10389.7 | 498.3 |
| 100,000 | 3 | 19.9 | 15.3 | 12778.5 | 116.0 |
| 100,000 | 4 | 11.6 | 74.3 | 27620.5 | 46.7 |

## Correccion (distancia de edicion 2 o menos): tiempo por consulta

| Palabras | Trie (ms) | Recorrer ArrayList (ms) |
|---:|---:|---:|
| 1,000 | 1.037 | 0.461 |
| 10,000 | 0.610 | 4.900 |
| 100,000 | 4.752 | 72.761 |

## Memoria

| Palabras | Nodos del trie | Nodos del radix | Memoria del trie (MB) | Memoria del radix (MB) |
|---:|---:|---:|---:|---:|
| 1,000 | 2,646 | 1,291 | 0.5 | 0.1 |
| 10,000 | 24,377 | 12,631 | 4.5 | 1.2 |
| 100,000 | 214,644 | 119,534 | 39.5 | 10.9 |
La memoria se mide con Runtime (heap usado despues de construir menos antes); es aproximada.

