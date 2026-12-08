'use strict';

/*
 * Interfaz del buscador. Toda la logica esta en el servidor (Java): esta pagina
 * solo pide resultados a /api y los muestra. Se usa textContent en vez de innerHTML
 * para que ninguna palabra pueda inyectar HTML.
 */

const $ = (id) => document.getElementById(id);

// ---------- comunicacion con el servidor ----------

async function api(ruta, parametros = {}, metodo = 'GET', cuerpo = undefined) {
  const opciones = { method: metodo, body: cuerpo };
  if (metodo === 'POST') {
    // El servidor exige esta cabecera en las peticiones que modifican datos
    opciones.headers = { 'X-TrieSearch': '1' };
  }
  const respuesta = await fetch('/api/' + ruta + '?' + new URLSearchParams(parametros), opciones);
  const datos = await respuesta.json();
  if (!respuesta.ok) {
    throw new Error(datos.error || 'Error del servidor');
  }
  return datos;
}

function avisar(texto, esError = false) {
  const mensaje = $('mensaje');
  mensaje.className = 'alert ' + (esError ? 'alert-danger' : 'alert-success');
  mensaje.textContent = texto;
}

/** Envuelve una accion para que cualquier error se muestre en el aviso en vez de perderse. */
function conAviso(accion) {
  return async (...argumentos) => {
    try {
      await accion(...argumentos);
    } catch (error) {
      avisar(error.message, true);
    }
  };
}

function formato(numero) {
  return Number(numero).toLocaleString('es-HN');
}

// ---------- estadisticas ----------

async function actualizarEstadisticas() {
  const datos = await api('estadisticas');
  $('cantidad').textContent = formato(datos.palabras);
  $('nodos').textContent = formato(datos.nodos);
  $('fuente').textContent = datos.fuente;
}

// ---------- buscador ----------

let ultimaBusqueda = 0;   // sirve para ignorar respuestas viejas que llegan tarde

function mostrarLista(id, elementos, esCorreccion) {
  const lista = $(id);
  lista.replaceChildren();
  if (elementos.length === 0) {
    const vacio = document.createElement('span');
    vacio.className = 'text-secondary small';
    vacio.textContent = 'Sin coincidencias';
    lista.append(vacio);
    return;
  }
  const consulta = $('consulta').value.trim().toLowerCase();
  for (const elemento of elementos) {
    const fila = document.createElement('button');
    fila.type = 'button';
    fila.className = 'list-group-item list-group-item-action d-flex justify-content-between align-items-center gap-2 palabra-sugerida';

    const palabra = document.createElement('span');
    // En las sugerencias se resalta la parte que ya se escribio
    if (!esCorreccion && elemento.palabra.startsWith(consulta)) {
      const escrito = document.createElement('strong');
      escrito.textContent = consulta;
      palabra.append(escrito, elemento.palabra.slice(consulta.length));
    } else {
      palabra.textContent = elemento.palabra;
    }

    const detalle = document.createElement('span');
    detalle.className = esCorreccion ? 'badge text-bg-warning' : 'badge text-bg-secondary';
    detalle.textContent = esCorreccion
      ? (elemento.distancia === 1 ? '1 cambio' : elemento.distancia + ' cambios')
      : 'frecuencia ' + formato(elemento.frecuencia);

    fila.append(palabra, detalle);
    fila.onclick = () => {
      $('consulta').value = elemento.palabra;
      buscar();
    };
    lista.append(fila);
  }
}

async function buscar() {
  const numero = ++ultimaBusqueda;
  const estado = $('estadoConsulta');
  try {
    const texto = $('consulta').value;
    const datos = await api('buscar', { q: texto, k: $('k').value });
    if (numero !== ultimaBusqueda) {
      return;
    }
    if (!datos.consulta) {
      estado.textContent = '';
      estado.className = 'fw-semibold mb-3';
    } else if (datos.exacta) {
      estado.textContent = 'Palabra del diccionario (frecuencia ' + formato(datos.frecuencia) + ')';
      estado.className = 'fw-semibold mb-3 text-success';
    } else {
      estado.textContent = 'No es una palabra del diccionario';
      estado.className = 'fw-semibold mb-3 text-danger';
    }
    mostrarLista('sugerencias', datos.sugerencias, false);
    mostrarLista('correcciones', datos.correcciones, true);
  } catch (error) {
    if (numero === ultimaBusqueda) {
      estado.textContent = error.message;
      estado.className = 'fw-semibold mb-3 text-danger';
      mostrarLista('sugerencias', [], false);
      mostrarLista('correcciones', [], true);
    }
  }
}

// ---------- diccionario ----------

let ultimaTabla = 0;

async function actualizarTabla() {
  const numero = ++ultimaTabla;
  const datos = await api('diccionario', { q: $('filtro').value, k: 100 });
  if (numero !== ultimaTabla) {
    return;
  }
  const cuerpo = $('tabla');
  cuerpo.replaceChildren();
  for (const elemento of datos.palabras) {
    const fila = cuerpo.insertRow();
    fila.insertCell().textContent = elemento.palabra;
    const celda = fila.insertCell();
    celda.className = 'text-end';
    celda.textContent = formato(elemento.frecuencia);
    fila.onclick = () => {
      $('palabra').value = elemento.palabra;
      $('frecuencia').value = elemento.frecuencia;
    };
  }
}

// ---------- recorrido del trie ----------

let ultimoRecorrido = 0;

function nodo(texto, clases) {
  const elemento = document.createElement('span');
  elemento.className = 'nodo ' + clases;
  elemento.textContent = texto;
  return elemento;
}

function flecha() {
  const elemento = document.createElement('span');
  elemento.className = 'flecha';
  elemento.textContent = '→';
  return elemento;
}

async function actualizarRecorrido() {
  const numero = ++ultimoRecorrido;
  const datos = await api('recorrido', { q: $('prefijo').value });
  if (numero !== ultimoRecorrido) {
    return;
  }
  const camino = $('camino');
  camino.replaceChildren(nodo('raíz', 'raiz'));
  datos.letras.forEach((letra, posicion) => {
    const esUltima = posicion === datos.letras.length - 1;
    let clases = letra.existe ? '' : 'falta';
    if (letra.existe && esUltima && datos.finDePalabra) {
      clases += ' fin';
    }
    camino.append(flecha(), nodo(letra.letra, clases));
  });

  const estado = $('estadoCamino');
  const siguientes = $('siguientes');
  if (datos.letras.length === 0) {
    estado.textContent = 'Escribe letras para seguir el camino.';
  } else if (!datos.completo) {
    estado.textContent = 'El recorrido se detiene: no hay ninguna rama con esa letra.';
  } else if (datos.finDePalabra) {
    estado.textContent = 'Fin de palabra (frecuencia ' + formato(datos.frecuencia) + ').';
  } else {
    estado.textContent = 'Camino de prefijo válido, pero todavía no es una palabra.';
  }
  siguientes.textContent = datos.completo && datos.siguientes
    ? 'Letras que pueden seguir: ' + datos.siguientes.split('').join(' ')
    : '';
}

// ---------- rendimiento ----------

let vigilante = null;   // temporizador que pregunta cada 2 segundos como va la medicion

/** Pregunta el estado de la medicion y lo muestra; mientras siga midiendo, vuelve a preguntar. */
async function consultarMedicion() {
  const datos = await api('benchmark');
  const estado = $('estadoMedicion');
  if (datos.estado === 'midiendo') {
    estado.textContent = 'Midiendo, espera un momento…';
    $('medir').disabled = true;
    if (vigilante === null) {
      vigilante = setInterval(conAviso(consultarMedicion), 2000);
    }
    return;
  }
  clearInterval(vigilante);
  vigilante = null;
  $('medir').disabled = false;
  if (datos.estado === 'ninguna') {
    estado.textContent = '';
    return;
  }
  estado.textContent = datos.estado === 'lista' ? 'Listo.' : 'No se pudo medir.';
  $('medicion').textContent = datos.resultado;
}

// ---------- eventos ----------

function mostrarPanel(nombre) {
  $('mensaje').className = 'alert d-none';   // el aviso de un panel no tiene sentido en otro
  for (const boton of document.querySelectorAll('[data-panel]')) {
    const activo = boton.dataset.panel === nombre;
    boton.classList.toggle('active', activo);
    $(boton.dataset.panel).classList.toggle('d-none', !activo);
  }
  if (nombre === 'diccionario') {
    conAviso(actualizarTabla)();
  } else if (nombre === 'recorrido') {
    conAviso(actualizarRecorrido)();
  } else if (nombre === 'rendimiento') {
    conAviso(consultarMedicion)();
  } else if (nombre === 'buscador') {
    $('consulta').focus();
  }
}

async function refrescarTodo() {
  await actualizarEstadisticas();
  await buscar();
  await actualizarTabla();
  await actualizarRecorrido();
}

$('consulta').oninput = buscar;
$('k').onchange = buscar;
$('filtro').oninput = conAviso(actualizarTabla);
$('prefijo').oninput = conAviso(actualizarRecorrido);

for (const boton of document.querySelectorAll('.ejemplo')) {
  boton.onclick = () => {
    $('consulta').value = boton.dataset.q;
    buscar();
  };
}
for (const boton of document.querySelectorAll('[data-panel]')) {
  boton.onclick = () => mostrarPanel(boton.dataset.panel);
}

$('gestion').onsubmit = conAviso(async (evento) => {
  evento.preventDefault();
  const datos = await api('insertar', { q: $('palabra').value, f: $('frecuencia').value }, 'POST');
  avisar('Guardada: «' + datos.palabra + '» con frecuencia ' + formato(datos.frecuencia) + '.');
  await refrescarTodo();
});

$('eliminar').onclick = conAviso(async () => {
  const datos = await api('eliminar', { q: $('palabra').value }, 'POST');
  avisar(datos.ok ? 'Palabra eliminada.' : 'Esa palabra no está en el diccionario.', !datos.ok);
  await refrescarTodo();
});

$('importar').onclick = conAviso(async () => {
  const archivo = $('archivo').files[0];
  if (!archivo) {
    throw new Error('Elige un archivo primero.');
  }
  const datos = await api('importar', {}, 'POST', archivo);
  avisar('Diccionario cargado: ' + formato(datos.palabras) + ' palabras.');
  await refrescarTodo();
});

$('restaurar').onclick = conAviso(async () => {
  const datos = await api('restaurar', {}, 'POST');
  avisar('Diccionario incluido restaurado: ' + formato(datos.palabras) + ' palabras.');
  await refrescarTodo();
});

$('medir').onclick = conAviso(async () => {
  $('medir').disabled = true;
  try {
    await api('benchmark', {}, 'POST');
  } catch (error) {
    $('medir').disabled = false;
    throw error;
  }
  await consultarMedicion();
});

conAviso(refrescarTodo)();
