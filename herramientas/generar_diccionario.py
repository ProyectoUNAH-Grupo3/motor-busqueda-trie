"""Genera src/main/resources/diccionario_es.txt a partir de la lista de frecuencias
de FrequencyWords (hermitdave, subtitulos de OpenSubtitles 2018, licencia CC BY-SA 4.0):
https://github.com/hermitdave/FrequencyWords  (archivo content/2018/es/es_full.txt)

Uso: python3 generar_diccionario.py es_full.txt salida.txt
Pasos: (1) deja solo palabras escritas con el alfabeto del proyecto, (2) quita las
letras sueltas que no son palabras, (3) descarta la variante sin tilde cuando existe
una con tilde 10 veces mas frecuente (en los subtitulos muchas veces se omiten las
tildes), (4) ordena por frecuencia y se queda con las 100 000 primeras.
"""
import sys
import unicodedata

VALIDAS = set("abcdefghijklmnopqrstuvwxyzñáéíóúü")
SIN_TILDE = str.maketrans("ñáéíóúü", "naeiouu")
LIMITE = 100000


def main(origen, destino):
    frecuencias = {}
    with open(origen, encoding="utf-8") as f:
        for linea in f:
            partes = linea.split()
            if len(partes) != 2:
                continue
            palabra = unicodedata.normalize("NFC", partes[0]).lower()
            if not palabra or any(c not in VALIDAS for c in palabra):
                continue
            if len(palabra) == 1 and palabra not in "aoyeu":
                continue
            frecuencias[palabra] = frecuencias.get(palabra, 0) + int(partes[1])

    # Mejor variante con tilde de cada palabra "plana"
    mejor_con_tilde = {}
    for palabra, frec in frecuencias.items():
        plana = palabra.translate(SIN_TILDE)
        if plana != palabra and frec > mejor_con_tilde.get(plana, 0):
            mejor_con_tilde[plana] = frec

    resultado = []
    for palabra, frec in frecuencias.items():
        if palabra.translate(SIN_TILDE) == palabra and mejor_con_tilde.get(palabra, 0) >= 10 * frec:
            continue   # variante sin tilde mucho menos usada que la correcta
        resultado.append((palabra, frec))
    resultado.sort(key=lambda x: (-x[1], x[0]))
    with open(destino, "w", encoding="utf-8", newline="\n") as f:
        for palabra, frec in resultado[:LIMITE]:
            f.write(f"{palabra} {frec}\n")
    print(len(resultado[:LIMITE]), "palabras escritas")


if __name__ == "__main__":
    main(sys.argv[1], sys.argv[2])
