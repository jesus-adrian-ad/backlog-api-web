/**
 * Módulo de notas: árbol de carpetas anidadas (crear, renombrar, mover, exportar y eliminar), lista con
 * búsqueda en título y contenido, notas fijadas, editor Markdown con pestañas Editar | Vista previa,
 * guardado automático, vínculo con un proyecto, ítem del backlog o lección de un curso e importación/exportación
 * de archivos .md.
 * En celular se muestra una sola columna a la vez: carpetas, lista o nota.
 */
import { api, consulta, descargar } from './api.js';
import { abrirFormulario, confirmar } from './dialogos.js';
import { TRAZOS, avisar, h, icono, mensajeError, parametrosUrl, reemplazar } from './dom.js';
import { montarModulo } from './layout.js';
import { renderizar } from './markdown.js';

const VINCULOS = {
  PROYECTO: { texto: 'Proyecto', destino: (id) => `items.html?proyectoId=${id}` },
  ITEM: { texto: 'Ítem', destino: (id) => `item.html?id=${id}` },
  LECCION: { texto: 'Lección', destino: (id) => `leccion.html?id=${id}` }
};

const ESPERA_GUARDADO = 800;
const ESPERA_BUSQUEDA = 300;
const CLAVE_ABIERTAS = 'notas.carpetasAbiertas';
const MESES = ['ene', 'feb', 'mar', 'abr', 'may', 'jun', 'jul', 'ago', 'sep', 'oct', 'nov', 'dic'];
const TEXTO_GUARDADO = {
  listo: 'Guardado',
  pendiente: 'Cambios sin guardar',
  guardando: 'Guardando…',
  error: 'No se pudo guardar'
};

const estado = {
  carpetas: [],
  abiertas: new Set(),
  ambito: { tipo: 'todas', carpetaId: null },
  q: '',
  lista: [],
  nota: null,
  modo: 'vista',
  guardado: 'listo',
  menuCarpeta: null,
  menuNota: false,
  vistaMovil: 'lista',
  temporizadorGuardado: null,
  temporizadorBusqueda: null,
  guardadoEnCurso: null,
  cambiosDuranteGuardado: false,
  contenedores: {}
};

function leerAbiertas() {
  try {
    return new Set(JSON.parse(localStorage.getItem(CLAVE_ABIERTAS) ?? '[]'));
  } catch {
    return new Set();
  }
}

function guardarAbiertas() {
  try {
    localStorage.setItem(CLAVE_ABIERTAS, JSON.stringify([...estado.abiertas]));
  } catch {
    return;
  }
}

function hijas(padreId) {
  return estado.carpetas.filter((carpeta) => carpeta.padreId === padreId);
}

function subarbol(carpetaId) {
  return [carpetaId, ...hijas(carpetaId).flatMap((hija) => subarbol(hija.id))];
}

function carpetaPorId(id) {
  return estado.carpetas.find((carpeta) => carpeta.id === id) ?? null;
}

function ruta(carpetaId) {
  const nombres = [];
  for (let actual = carpetaPorId(carpetaId); actual; actual = carpetaPorId(actual.padreId)) {
    nombres.unshift(actual.nombre);
  }
  return nombres;
}

function totalNotas(carpetaId) {
  return subarbol(carpetaId).reduce((suma, id) => suma + (carpetaPorId(id)?.notas ?? 0), 0);
}

function nombreArchivo(texto) {
  return texto.replace(/[\\/:*?"<>|]+/g, '-').trim() || 'nota';
}

function fechaRelativa(instante) {
  const fecha = new Date(instante);
  const minutos = Math.round((Date.now() - fecha.getTime()) / 60000);
  if (minutos < 1) {
    return 'hace un momento';
  }
  if (minutos < 60) {
    return `hace ${minutos} min`;
  }
  const hoy = new Date();
  const ayer = new Date(hoy.getFullYear(), hoy.getMonth(), hoy.getDate() - 1);
  if (fecha.toDateString() === hoy.toDateString()) {
    return fecha.toLocaleTimeString('es-MX', { hour: '2-digit', minute: '2-digit' });
  }
  if (fecha.toDateString() === ayer.toDateString()) {
    return 'ayer';
  }
  const base = `${String(fecha.getDate()).padStart(2, '0')} ${MESES[fecha.getMonth()]}`;
  return fecha.getFullYear() === hoy.getFullYear() ? base : `${base} ${fecha.getFullYear()}`;
}

function actualizarUrl() {
  const { ambito, q, nota } = estado;
  const parametros = {
    carpeta: ambito.tipo === 'carpeta' ? ambito.carpetaId : null,
    fijadas: ambito.tipo === 'fijadas' ? '1' : null,
    q: q || null,
    nota: nota?.id ?? null
  };
  window.history.replaceState(null, '', `notas.html${consulta(parametros)}`);
}

function cambiarVistaMovil(vista) {
  estado.vistaMovil = vista;
  const app = document.querySelector('.app');
  app.classList.toggle('notas--ver-nota', vista === 'nota');
  app.classList.toggle('notas--ver-carpetas', vista === 'carpetas');
}

function opcionesCarpeta(excluir = new Set()) {
  const opciones = [{ valor: '', texto: 'Sin carpeta (raíz)' }];
  const recorrer = (padreId) => hijas(padreId).forEach((carpeta) => {
    if (excluir.has(carpeta.id)) {
      return;
    }
    opciones.push({ valor: carpeta.id, texto: ruta(carpeta.id).join(' / ') });
    recorrer(carpeta.id);
  });
  recorrer(null);
  return opciones;
}

async function cargarCarpetas() {
  estado.carpetas = await api('/carpetas');
}

async function cargarLista() {
  const { ambito, q } = estado;
  const filtros = q
    ? { q }
    : { carpetaId: ambito.tipo === 'carpeta' ? ambito.carpetaId : null, fijadas: ambito.tipo === 'fijadas' };
  const pagina = await api(`/notas${consulta({ ...filtros, tamano: 500 })}`);
  estado.lista = pagina.contenido;
  pintarLista();
}

async function recargarTodo() {
  await cargarCarpetas();
  pintarLateral();
  await cargarLista();
}

async function elegirAmbito(ambito) {
  await guardarAhora();
  estado.ambito = ambito;
  estado.q = '';
  estado.menuCarpeta = null;
  pintarLateral();
  await cargarLista();
  actualizarUrl();
  cambiarVistaMovil('lista');
}

async function nuevaCarpeta(padreId) {
  const datos = await abrirFormulario({
    titulo: 'Nueva carpeta',
    subtitulo: padreId ? ruta(padreId).join(' / ') : 'En la raíz',
    campos: [{ nombre: 'nombre', etiqueta: 'Nombre', requerido: true, maximo: 100 }],
    textoConfirmar: 'Crear carpeta'
  });
  if (!datos) {
    return;
  }
  try {
    const carpeta = await api('/carpetas', { metodo: 'POST', cuerpo: { nombre: datos.nombre, padreId } });
    if (padreId) {
      estado.abiertas.add(padreId);
      guardarAbiertas();
    }
    await cargarCarpetas();
    await elegirAmbito({ tipo: 'carpeta', carpetaId: carpeta.id });
  } catch (error) {
    avisar(mensajeError(error), true);
  }
}

async function editarCarpeta(carpeta, { mover }) {
  const campos = mover
    ? [{ nombre: 'padreId', etiqueta: 'Mover dentro de', tipo: 'select', opciones: opcionesCarpeta(new Set(subarbol(carpeta.id))), valor: carpeta.padreId ?? '' }]
    : [{ nombre: 'nombre', etiqueta: 'Nombre', requerido: true, maximo: 100, valor: carpeta.nombre }];
  const datos = await abrirFormulario({
    titulo: mover ? 'Mover carpeta' : 'Renombrar carpeta',
    subtitulo: ruta(carpeta.id).join(' / '),
    campos,
    textoConfirmar: mover ? 'Mover' : 'Guardar'
  });
  if (!datos) {
    return;
  }
  const cuerpo = mover
    ? { nombre: carpeta.nombre, padreId: datos.padreId ? Number(datos.padreId) : null }
    : { nombre: datos.nombre, padreId: carpeta.padreId };
  try {
    await api(`/carpetas/${carpeta.id}`, { metodo: 'PUT', cuerpo });
    estado.menuCarpeta = null;
    await recargarTodo();
  } catch (error) {
    avisar(mensajeError(error), true);
  }
}

async function eliminarCarpeta(carpeta) {
  const subcarpetas = subarbol(carpeta.id).length - 1;
  const notas = totalNotas(carpeta.id);
  const aceptado = await confirmar({
    titulo: `¿Eliminar "${carpeta.nombre}"?`,
    mensaje: `Se eliminarán también ${subcarpetas} ${subcarpetas === 1 ? 'subcarpeta' : 'subcarpetas'} y `
      + `${notas} ${notas === 1 ? 'nota' : 'notas'}. No se puede deshacer; si quieres conservarlas, exporta la carpeta antes.`,
    textoConfirmar: 'Eliminar'
  });
  if (!aceptado) {
    return;
  }
  try {
    await api(`/carpetas/${carpeta.id}`, { metodo: 'DELETE' });
    const eliminadas = new Set(subarbol(carpeta.id));
    if (estado.nota && eliminadas.has(estado.nota.carpetaId)) {
      estado.nota = null;
      estado.guardado = 'listo';
      pintarEditor();
    }
    await cargarCarpetas();
    await elegirAmbito({ tipo: 'todas', carpetaId: null });
    avisar('Carpeta eliminada');
  } catch (error) {
    avisar(mensajeError(error), true);
  }
}

function menuCarpeta(carpeta) {
  const accion = (texto, alHacer) => h('button', {
    type: 'button',
    role: 'menuitem',
    onclick: () => {
      estado.menuCarpeta = null;
      pintarLateral();
      alHacer();
    }
  }, texto);
  return h('div', { class: 'menu-acciones', role: 'menu', 'aria-label': `Acciones de ${carpeta.nombre}` },
    accion('Nueva subcarpeta', () => nuevaCarpeta(carpeta.id)),
    accion('Renombrar', () => editarCarpeta(carpeta, { mover: false })),
    accion('Mover a…', () => editarCarpeta(carpeta, { mover: true })),
    accion('Exportar (.zip)', () => descargar(`/notas/exportar?carpetaId=${carpeta.id}`, `${nombreArchivo(carpeta.nombre)}.zip`)
      .catch((error) => avisar(mensajeError(error), true))),
    accion('Eliminar', () => eliminarCarpeta(carpeta)));
}

function filaCarpeta(carpeta, nivel) {
  const tieneHijas = hijas(carpeta.id).length > 0;
  const abierta = estado.abiertas.has(carpeta.id);
  const activa = estado.ambito.tipo === 'carpeta' && estado.ambito.carpetaId === carpeta.id && !estado.q;
  const flecha = icono(TRAZOS.flecha, 12);
  if (abierta) {
    flecha.classList.add('arbol__flecha--abierta');
  }
  const fila = h('div', { class: activa ? 'arbol__fila arbol__fila--activa' : 'arbol__fila', style: { 'padding-left': `${4 + nivel * 16}px` } },
    h('button', {
      type: 'button',
      class: 'arbol__alternar',
      hidden: !tieneHijas,
      'aria-expanded': String(abierta),
      'aria-label': `${abierta ? 'Contraer' : 'Expandir'} ${carpeta.nombre}`,
      onclick: () => {
        if (abierta) {
          estado.abiertas.delete(carpeta.id);
        } else {
          estado.abiertas.add(carpeta.id);
        }
        guardarAbiertas();
        pintarLateral();
      }
    }, flecha),
    h('button', {
      type: 'button',
      class: 'arbol__elegir',
      'aria-current': activa ? 'true' : null,
      onclick: () => elegirAmbito({ tipo: 'carpeta', carpetaId: carpeta.id })
    }, icono(TRAZOS.carpeta, 16), h('span', { class: 'arbol__nombre' }, carpeta.nombre),
    h('span', { class: 'arbol__contador' }, totalNotas(carpeta.id))),
    h('button', {
      type: 'button',
      class: 'arbol__mas',
      'aria-haspopup': 'menu',
      'aria-expanded': String(estado.menuCarpeta === carpeta.id),
      'aria-label': `Acciones de ${carpeta.nombre}`,
      onclick: () => {
        estado.menuCarpeta = estado.menuCarpeta === carpeta.id ? null : carpeta.id;
        pintarLateral();
      }
    }, '⋯'));
  const partes = [fila];
  if (estado.menuCarpeta === carpeta.id) {
    partes.push(menuCarpeta(carpeta));
  }
  if (abierta) {
    hijas(carpeta.id).forEach((hija) => partes.push(...filaCarpeta(hija, nivel + 1)));
  }
  return partes;
}

function importar() {
  const selector = h('input', { type: 'file', multiple: true, accept: '.md,.markdown,.txt,text/markdown,text/plain', hidden: true });
  selector.addEventListener('change', async () => {
    const archivos = [...selector.files];
    selector.remove();
    if (archivos.length === 0) {
      return;
    }
    const formulario = new FormData();
    archivos.forEach((archivo) => formulario.append('archivos', archivo));
    const carpetaId = estado.ambito.tipo === 'carpeta' ? estado.ambito.carpetaId : null;
    try {
      const notas = await api(`/notas/importar${consulta({ carpetaId })}`, { metodo: 'POST', cuerpo: formulario });
      avisar(`${notas.length} ${notas.length === 1 ? 'nota importada' : 'notas importadas'}`);
      await recargarTodo();
    } catch (error) {
      avisar(mensajeError(error), true);
    }
  });
  document.body.append(selector);
  selector.click();
}

function pintarLateral() {
  const { ambito, q } = estado;
  const entrada = (texto, trazos, tipo, cuenta) => h('button', {
    type: 'button',
    class: ambito.tipo === tipo && !q ? 'lateral__enlace lateral__enlace--activo arbol__especial' : 'lateral__enlace arbol__especial',
    'aria-current': ambito.tipo === tipo && !q ? 'true' : null,
    onclick: () => elegirAmbito({ tipo, carpetaId: null })
  }, icono(trazos, 16), h('span', { class: 'lateral__nombre' }, texto), h('span', { class: 'lateral__contador' }, cuenta));
  const total = estado.carpetas.reduce((suma, carpeta) => suma + carpeta.notas, 0);
  reemplazar(estado.contenedores.lateral,
    h('button', { type: 'button', class: 'boton boton--secundario boton--chico solo-movil', onclick: () => cambiarVistaMovil('lista') }, '‹ Volver a la lista'),
    h('div', { class: 'marca' },
      h('span', { class: 'marca__mark' },
        h('span', { class: 'marca__bracket' }, '<'), 'YiSoft', h('span', { class: 'marca__bracket' }, '/>')),
      h('span', { class: 'marca__etiqueta' }, 'Notas')),
    h('nav', { class: 'lateral__nav', 'aria-label': 'Accesos' },
      entrada('Fijadas', TRAZOS.fijar, 'fijadas', ''),
      entrada('Todas las notas', ['M4 6h16', 'M4 12h16', 'M4 18h10'], 'todas', ''),
      h('a', { href: 'reuniones.html', class: 'lateral__enlace arbol__especial' },
        icono(['M7 3v4', 'M17 3v4', 'M4 9h16', 'M5 5h14a1 1 0 0 1 1 1v13a1 1 0 0 1-1 1H5a1 1 0 0 1-1-1V6a1 1 0 0 1 1-1z'], 16),
        h('span', { class: 'lateral__nombre' }, 'Reuniones'))),
    h('nav', { class: 'lateral__nav arbol', 'aria-label': 'Carpetas' },
      h('div', { class: 'arbol__cabecera' },
        h('span', { class: 'lateral__seccion' }, 'Carpetas'),
        h('button', { type: 'button', class: 'arbol__mas', 'aria-label': 'Nueva carpeta en la raíz', onclick: () => nuevaCarpeta(null) },
          icono(TRAZOS.nuevaCarpeta, 16))),
      estado.carpetas.length === 0
        ? h('p', { class: 'arbol__vacio' }, `Aún no hay carpetas${total ? '' : ' ni notas'}. Crea la primera con el botón +.`)
        : hijas(null).flatMap((carpeta) => filaCarpeta(carpeta, 0))),
    h('div', { class: 'arbol__pie' },
      h('button', { type: 'button', class: 'lateral__accion arbol__boton', onclick: importar }, icono(TRAZOS.subir, 16), 'Importar archivos .md'),
      h('button', {
        type: 'button',
        class: 'lateral__accion arbol__boton',
        onclick: () => descargar('/notas/exportar', 'notas.zip').catch((error) => avisar(mensajeError(error), true))
      }, icono(TRAZOS.descargar, 16), 'Exportar todo (.zip)')));
}

function tituloLista() {
  const { ambito, q } = estado;
  if (q) {
    return { ruta: 'Búsqueda en todas las notas', titulo: 'Resultados' };
  }
  if (ambito.tipo === 'fijadas') {
    return { ruta: 'Notas', titulo: 'Fijadas' };
  }
  if (ambito.tipo === 'carpeta') {
    const segmentos = ruta(ambito.carpetaId);
    return { ruta: segmentos.slice(0, -1).join(' / ') || 'Carpeta', titulo: segmentos.at(-1) ?? 'Carpeta' };
  }
  return { ruta: 'Notas', titulo: 'Todas las notas' };
}

async function nuevaNota() {
  await guardarAhora();
  const carpetaId = estado.ambito.tipo === 'carpeta' ? estado.ambito.carpetaId : null;
  try {
    const nota = await api('/notas', { metodo: 'POST', cuerpo: { titulo: 'Nota sin título', contenido: '', carpetaId } });
    estado.q = '';
    await recargarTodo();
    await abrirNota(nota.id, { modo: 'editar' });
    document.getElementById('nota-titulo')?.select();
  } catch (error) {
    avisar(mensajeError(error), true);
  }
}

function pintarLista() {
  const { ruta: migas, titulo } = tituloLista();
  const busqueda = h('input', {
    type: 'search',
    maxlength: 100,
    placeholder: 'Buscar en títulos y contenido…',
    'aria-label': 'Buscar en todas las notas'
  });
  busqueda.value = estado.q;
  busqueda.addEventListener('input', () => {
    clearTimeout(estado.temporizadorBusqueda);
    estado.temporizadorBusqueda = setTimeout(async () => {
      estado.q = busqueda.value.trim();
      pintarLateral();
      await cargarLista();
      actualizarUrl();
      const campo = estado.contenedores.lista.querySelector('input[type="search"]');
      campo.focus();
      campo.setSelectionRange(campo.value.length, campo.value.length);
    }, ESPERA_BUSQUEDA);
  });
  reemplazar(estado.contenedores.lista,
    h('div', { class: 'notas-lista__cabecera' },
      h('div', { class: 'notas-lista__fila' },
        h('button', { type: 'button', class: 'boton boton--secundario boton--chico solo-movil', onclick: () => cambiarVistaMovil('carpetas') },
          icono(TRAZOS.carpeta, 16), 'Carpetas'),
        h('div', { class: 'notas-lista__titulos' },
          h('span', { class: 'encabezado__ruta' }, migas),
          h('h1', {}, titulo)),
        h('button', { type: 'button', class: 'boton boton--primario boton--chico', onclick: nuevaNota }, '+ Nota')),
      h('label', { class: 'buscador' }, icono(TRAZOS.buscar, 16), busqueda),
      estado.q && h('span', { class: 'texto-tenue', role: 'status' },
        `${estado.lista.length} ${estado.lista.length === 1 ? 'nota contiene' : 'notas contienen'} «${estado.q}»`)),
    estado.lista.length === 0
      ? h('p', { class: 'vacio notas-lista__vacio' }, estado.q ? 'Ninguna nota coincide.' : 'No hay notas aquí. Crea una con «+ Nota».')
      : h('ul', { class: 'notas-lista__items' }, estado.lista.map((nota) => h('li', {},
        h('button', {
          type: 'button',
          class: estado.nota?.id === nota.id ? 'nota-fila nota-fila--activa' : 'nota-fila',
          'aria-current': estado.nota?.id === nota.id ? 'true' : null,
          onclick: () => abrirNota(nota.id)
        },
        h('span', { class: 'nota-fila__cabecera' },
          nota.fijada && h('span', { class: 'nota-fila__pin', title: 'Fijada' }, icono(TRAZOS.fijar, 14), h('span', { class: 'solo-lectores' }, 'Fijada')),
          h('span', { class: 'nota-fila__titulo' }, nota.titulo),
          h('span', { class: 'nota-fila__fecha' }, fechaRelativa(nota.actualizadoEn))),
        nota.extracto && h('span', { class: 'nota-fila__extracto' }, nota.extracto),
        h('span', { class: 'nota-fila__etiquetas' },
          nota.carpetaId && !(estado.ambito.tipo === 'carpeta' && estado.ambito.carpetaId === nota.carpetaId && !estado.q)
            && h('span', { class: 'chip-mini' }, carpetaPorId(nota.carpetaId)?.nombre ?? ''),
          nota.vinculo && h('span', { class: 'chip-mini chip-mini--vinculo' }, VINCULOS[nota.vinculo.tipo].texto)))))));
}

function cuerpoNota(nota) {
  return {
    titulo: nota.titulo.trim(),
    contenido: nota.contenido,
    carpetaId: nota.carpetaId,
    proyectoId: nota.vinculo?.tipo === 'PROYECTO' ? nota.vinculo.id : null,
    itemId: nota.vinculo?.tipo === 'ITEM' ? nota.vinculo.id : null,
    leccionId: nota.vinculo?.tipo === 'LECCION' ? nota.vinculo.id : null
  };
}

function marcarGuardado(valor) {
  estado.guardado = valor;
  const indicador = document.getElementById('nota-guardado');
  if (indicador) {
    indicador.textContent = valor === 'listo' && estado.nota
      ? `Guardado · ${fechaRelativa(estado.nota.actualizadoEn)}`
      : TEXTO_GUARDADO[valor];
    indicador.className = `nota-guardado nota-guardado--${valor}`;
  }
}

async function guardar() {
  if (!estado.nota.titulo.trim()) {
    marcarGuardado('error');
    avisar('La nota necesita un título para guardarse', true);
    return;
  }
  const id = estado.nota.id;
  estado.cambiosDuranteGuardado = false;
  marcarGuardado('guardando');
  try {
    const guardada = await api(`/notas/${id}`, { metodo: 'PUT', cuerpo: cuerpoNota(estado.nota) });
    if (estado.nota?.id !== id) {
      return;
    }
    estado.nota.actualizadoEn = guardada.actualizadoEn;
    if (estado.cambiosDuranteGuardado) {
      marcarGuardado('pendiente');
      estado.temporizadorGuardado = setTimeout(guardarAhora, ESPERA_GUARDADO);
    } else {
      marcarGuardado('listo');
    }
    await recargarTodo();
  } catch (error) {
    marcarGuardado('error');
    avisar(mensajeError(error), true);
  }
}

async function guardarAhora() {
  clearTimeout(estado.temporizadorGuardado);
  if (estado.guardadoEnCurso) {
    await estado.guardadoEnCurso;
  }
  if (!estado.nota || estado.guardado === 'listo') {
    return;
  }
  estado.guardadoEnCurso = guardar();
  try {
    await estado.guardadoEnCurso;
  } finally {
    estado.guardadoEnCurso = null;
  }
}

function programarGuardado() {
  if (estado.guardado === 'guardando') {
    estado.cambiosDuranteGuardado = true;
    return;
  }
  marcarGuardado('pendiente');
  clearTimeout(estado.temporizadorGuardado);
  estado.temporizadorGuardado = setTimeout(guardarAhora, ESPERA_GUARDADO);
}

async function abrirNota(id, { modo } = {}) {
  await guardarAhora();
  try {
    estado.nota = await api(`/notas/${id}`);
    estado.guardado = 'listo';
    estado.menuNota = false;
    estado.modo = modo ?? (estado.nota.contenido.trim() ? 'vista' : 'editar');
    pintarEditor();
    pintarLista();
    actualizarUrl();
    cambiarVistaMovil('nota');
  } catch (error) {
    avisar(mensajeError(error), true);
  }
}

async function alternarFijada() {
  await guardarAhora();
  try {
    const nota = await api(`/notas/${estado.nota.id}/fijada`, { metodo: 'PATCH', cuerpo: { fijada: !estado.nota.fijada } });
    estado.nota.fijada = nota.fijada;
    estado.nota.actualizadoEn = nota.actualizadoEn;
    pintarEditor();
    await cargarLista();
  } catch (error) {
    avisar(mensajeError(error), true);
  }
}

async function opcionesVinculo() {
  const [espacios, items] = await Promise.all([
    api('/espacios'),
    api(`/items${consulta({ estado: ['BACKLOG', 'EN_PROGRESO', 'BLOQUEADO'], orden: 'ACTUALIZADO', tamano: 500 })}`)
  ]);
  const proyectos = (await Promise.all(espacios.map((espacio) => api(`/espacios/${espacio.id}/proyectos`))))
    .flatMap((lista, indice) => lista.map((proyecto) => ({ ...proyecto, espacio: espacios[indice].nombre })));
  return [
    { valor: '', texto: 'Sin vínculo' },
    ...proyectos.map((proyecto) => ({ valor: `PROYECTO:${proyecto.id}`, texto: `Proyecto · ${proyecto.espacio} / ${proyecto.nombre}` })),
    ...items.contenido.map((item) => ({ valor: `ITEM:${item.id}`, texto: `Ítem · ${item.titulo} (${item.proyectoNombre})` }))
  ];
}

async function cambiarVinculo() {
  let opciones;
  try {
    opciones = await opcionesVinculo();
  } catch (error) {
    avisar(mensajeError(error), true);
    return;
  }
  const actual = estado.nota.vinculo ? `${estado.nota.vinculo.tipo}:${estado.nota.vinculo.id}` : '';
  if (actual && !opciones.some((opcion) => opcion.valor === actual)) {
    opciones.splice(1, 0, { valor: actual, texto: `${VINCULOS[estado.nota.vinculo.tipo].texto} · ${estado.nota.vinculo.titulo}` });
  }
  const datos = await abrirFormulario({
    titulo: 'Vincular nota',
    subtitulo: estado.nota.titulo,
    descripcion: 'La nota aparecerá en el detalle del ítem vinculado. Solo se listan ítems pendientes.',
    campos: [{ nombre: 'vinculo', etiqueta: 'Proyecto o ítem', tipo: 'select', opciones, valor: actual }],
    textoConfirmar: 'Guardar vínculo'
  });
  if (!datos) {
    return;
  }
  const [tipo, id] = datos.vinculo ? datos.vinculo.split(':') : [];
  estado.nota.vinculo = tipo ? { tipo, id: Number(id) } : null;
  estado.guardado = 'pendiente';
  await guardarAhora();
  estado.nota = await api(`/notas/${estado.nota.id}`);
  pintarEditor();
}

async function moverNota() {
  const datos = await abrirFormulario({
    titulo: 'Mover nota',
    subtitulo: estado.nota.titulo,
    campos: [{ nombre: 'carpetaId', etiqueta: 'Carpeta', tipo: 'select', opciones: opcionesCarpeta(), valor: estado.nota.carpetaId ?? '' }],
    textoConfirmar: 'Mover'
  });
  if (!datos) {
    return;
  }
  estado.nota.carpetaId = datos.carpetaId ? Number(datos.carpetaId) : null;
  estado.guardado = 'pendiente';
  await guardarAhora();
  pintarEditor();
}

async function eliminarNota() {
  const aceptado = await confirmar({
    titulo: `¿Eliminar "${estado.nota.titulo}"?`,
    mensaje: 'La nota se elimina de forma permanente. Si quieres conservarla, descárgala antes como .md.',
    textoConfirmar: 'Eliminar'
  });
  if (!aceptado) {
    return;
  }
  try {
    clearTimeout(estado.temporizadorGuardado);
    await api(`/notas/${estado.nota.id}`, { metodo: 'DELETE' });
    estado.nota = null;
    estado.guardado = 'listo';
    pintarEditor();
    await recargarTodo();
    actualizarUrl();
    cambiarVistaMovil('lista');
    avisar('Nota eliminada');
  } catch (error) {
    avisar(mensajeError(error), true);
  }
}

function enlaceVinculo(vinculo) {
  const destino = VINCULOS[vinculo.tipo].destino(vinculo.id);
  return h('a', { class: 'chip-vinculo', href: destino },
    icono(TRAZOS.vinculo, 14),
    h('span', {}, `${VINCULOS[vinculo.tipo].texto} · ${vinculo.titulo}`),
    h('span', { class: 'chip-vinculo__contexto' }, vinculo.contexto));
}

function contenidoNota() {
  const nota = estado.nota;
  if (estado.modo === 'vista') {
    const articulo = h('article', { class: 'md', id: 'panel-nota', role: 'tabpanel', 'aria-labelledby': 'pestana-vista' });
    if (nota.contenido.trim()) {
      articulo.append(renderizar(nota.contenido));
    } else {
      articulo.append(h('p', { class: 'texto-tenue' }, 'Esta nota está vacía. Cambia a «Editar» para escribir en Markdown.'));
    }
    return articulo;
  }
  const texto = h('textarea', {
    id: 'panel-nota',
    class: 'nota-texto',
    role: 'tabpanel',
    'aria-labelledby': 'pestana-editar',
    spellcheck: 'true',
    placeholder: '# Título\n\nEscribe en Markdown: **negritas**, listas con -, tareas con - [ ], código con ```…'
  });
  texto.value = nota.contenido;
  texto.addEventListener('input', () => {
    nota.contenido = texto.value;
    document.getElementById('nota-palabras').textContent = contarPalabras(texto.value);
    programarGuardado();
  });
  return texto;
}

function contarPalabras(texto) {
  const total = texto.split(/\s+/).filter(Boolean).length;
  return `${total} ${total === 1 ? 'palabra' : 'palabras'}`;
}

function pintarEditor() {
  const contenedor = estado.contenedores.editor;
  const nota = estado.nota;
  if (!nota) {
    reemplazar(contenedor,
      h('div', { class: 'notas-editor__vacio' },
        icono(TRAZOS.nota, 40),
        h('p', {}, 'Elige una nota de la lista o crea una nueva.'),
        h('button', { type: 'button', class: 'boton boton--primario', onclick: nuevaNota }, '+ Nueva nota')));
    return;
  }
  const titulo = h('input', { id: 'nota-titulo', class: 'nota-titulo', maxlength: 200, 'aria-label': 'Título de la nota' });
  titulo.value = nota.titulo;
  titulo.addEventListener('input', () => {
    nota.titulo = titulo.value;
    programarGuardado();
  });
  const pestana = (modo, texto) => h('button', {
    type: 'button',
    role: 'tab',
    id: `pestana-${modo}`,
    'aria-selected': String(estado.modo === modo),
    'aria-controls': 'panel-nota',
    class: estado.modo === modo ? 'pestana pestana--activa' : 'pestana',
    onclick: () => {
      estado.modo = modo;
      pintarEditor();
      if (modo === 'editar') {
        document.getElementById('panel-nota')?.focus();
      }
    }
  }, texto);
  const migas = [...(nota.carpetaId ? ruta(nota.carpetaId) : ['Sin carpeta'])].join(' / ');
  reemplazar(contenedor,
    h('header', { class: 'notas-editor__barra' },
      h('button', { type: 'button', class: 'boton boton--secundario boton--chico solo-movil', onclick: () => cambiarVistaMovil('lista') }, '‹ Notas'),
      h('span', { class: 'notas-editor__migas' }, migas),
      h('span', { id: 'nota-guardado', class: `nota-guardado nota-guardado--${estado.guardado}`, role: 'status', 'aria-live': 'polite' }),
      h('button', {
        type: 'button',
        class: 'boton boton--secundario boton--chico',
        'aria-pressed': String(nota.fijada),
        onclick: alternarFijada
      }, icono(TRAZOS.fijar, 16), nota.fijada ? 'Fijada' : 'Fijar'),
      h('button', {
        type: 'button',
        class: 'boton boton--secundario boton--chico',
        onclick: async () => {
          await guardarAhora();
          descargar(`/notas/${nota.id}/exportar`, `${nombreArchivo(nota.titulo)}.md`).catch((error) => avisar(mensajeError(error), true));
        }
      }, icono(TRAZOS.descargar, 16), '.md'),
      h('div', { class: 'menu-contenedor' },
        h('button', {
          type: 'button',
          class: 'boton boton--secundario boton--chico',
          'aria-haspopup': 'menu',
          'aria-expanded': String(estado.menuNota),
          'aria-label': 'Más acciones de la nota',
          onclick: () => {
            estado.menuNota = !estado.menuNota;
            pintarEditor();
          }
        }, '⋯'),
        estado.menuNota && h('div', { class: 'menu-acciones menu-acciones--flotante', role: 'menu' },
          h('button', { type: 'button', role: 'menuitem', onclick: () => { estado.menuNota = false; moverNota(); } }, 'Mover a carpeta…'),
          h('button', { type: 'button', role: 'menuitem', onclick: () => { estado.menuNota = false; eliminarNota(); } }, 'Eliminar nota')))),
    h('div', { class: 'notas-editor__cuerpo' },
      titulo,
      h('div', { class: 'nota-vinculo' },
        nota.vinculo && h('span', { class: 'texto-tenue' }, 'Vinculada a'),
        nota.vinculo && enlaceVinculo(nota.vinculo),
        h('button', { type: 'button', class: 'boton-enlace', onclick: cambiarVinculo }, nota.vinculo ? 'Cambiar' : '+ Vincular a proyecto o ítem')),
      h('div', { class: 'pestanas pestanas--nota', role: 'tablist', 'aria-label': 'Modo de la nota' },
        pestana('editar', 'Editar'),
        pestana('vista', 'Vista previa'),
        h('span', { class: 'pestanas__extra texto-tenue' }, 'Markdown · ', h('span', { id: 'nota-palabras' }, contarPalabras(nota.contenido)))),
      contenidoNota()));
  marcarGuardado(estado.guardado);
}

async function iniciar() {
  await montarModulo('notas');
  estado.contenedores = {
    lateral: document.getElementById('lateral'),
    lista: document.getElementById('lista-notas'),
    editor: document.getElementById('principal')
  };
  estado.abiertas = leerAbiertas();
  const parametros = parametrosUrl();
  const carpeta = Number(parametros.get('carpeta')) || null;
  estado.ambito = parametros.get('fijadas') ? { tipo: 'fijadas', carpetaId: null }
    : carpeta ? { tipo: 'carpeta', carpetaId: carpeta } : { tipo: 'todas', carpetaId: null };
  estado.q = parametros.get('q') ?? '';
  await cargarCarpetas();
  if (estado.ambito.tipo === 'carpeta' && !carpetaPorId(estado.ambito.carpetaId)) {
    estado.ambito = { tipo: 'todas', carpetaId: null };
  }
  pintarLateral();
  await cargarLista();
  const notaId = Number(parametros.get('nota')) || null;
  if (notaId) {
    await abrirNota(notaId);
  } else {
    pintarEditor();
    cambiarVistaMovil('lista');
  }
  estado.contenedores.editor.removeAttribute('aria-busy');

  document.addEventListener('keydown', (evento) => {
    if ((evento.ctrlKey || evento.metaKey) && evento.key.toLowerCase() === 's' && estado.nota) {
      evento.preventDefault();
      guardarAhora();
    }
    if (evento.key === 'Escape' && (estado.menuCarpeta || estado.menuNota)) {
      estado.menuCarpeta = null;
      estado.menuNota = false;
      pintarLateral();
      pintarEditor();
    }
  });
  window.addEventListener('beforeunload', (evento) => {
    if (estado.guardado === 'pendiente' || estado.guardado === 'guardando') {
      evento.preventDefault();
    }
  });
  window.addEventListener('pagehide', () => {
    guardarAhora();
  });
}

iniciar();
