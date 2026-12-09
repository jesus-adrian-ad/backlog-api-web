/**
 * Ruta de aprendizaje como mapa de nodos: cada curso se acomoda por niveles según sus cursos previos dentro de la
 * ruta (sin arrastrar) y las flechas marcan el orden sugerido. El panel muestra el curso elegido. En celular el
 * mapa se presenta como lista por niveles. También permite editar la ruta, agregar o quitar cursos y eliminarla.
 */
import { api } from './api.js';
import { TEXTO_ESTADO, montarCursos, textoMeta } from './cursos-comun.js';
import { abrirFormulario, confirmar } from './dialogos.js';
import { avisar, barraAvance, h, mensajeError, numeroParametro, reemplazar } from './dom.js';

const NODO_ANCHO = 220;
const NODO_ALTO = 92;
const SEPARACION = 36;
const FILA = 148;
const MARGEN = 32;
const SVG = 'http://www.w3.org/2000/svg';
const VISTA_MOVIL = '(max-width: 760px)';

const vista = { ruta: null, seleccionado: null, contenedor: null };

function niveles(nodos) {
  const porId = new Map(nodos.map((nodo) => [nodo.id, nodo]));
  const nivel = new Map();
  const calcular = (nodo) => {
    if (!nivel.has(nodo.id)) {
      nivel.set(nodo.id, nodo.previos.length === 0 ? 0 : 1 + Math.max(...nodo.previos.map((id) => calcular(porId.get(id)))));
    }
    return nivel.get(nodo.id);
  };
  nodos.forEach(calcular);
  const filas = [];
  nodos.forEach((nodo) => {
    (filas[nivel.get(nodo.id)] ??= []).push(nodo);
  });
  return filas;
}

function posiciones(filas) {
  const ancho = Math.max(...filas.map((fila) => fila.length)) * (NODO_ANCHO + SEPARACION) - SEPARACION + MARGEN * 2;
  const centroX = new Map();
  const resultado = new Map();
  filas.forEach((fila, indiceFila) => {
    const ordenada = indiceFila === 0
      ? [...fila].sort((a, b) => a.titulo.localeCompare(b.titulo))
      : [...fila].sort((a, b) => promedio(a, centroX) - promedio(b, centroX));
    const total = ordenada.length * NODO_ANCHO + (ordenada.length - 1) * SEPARACION;
    ordenada.forEach((nodo, indice) => {
      const x = (ancho - total) / 2 + indice * (NODO_ANCHO + SEPARACION);
      resultado.set(nodo.id, { x, y: MARGEN + indiceFila * FILA });
      centroX.set(nodo.id, x + NODO_ANCHO / 2);
    });
  });
  return { resultado, ancho, alto: MARGEN * 2 + (filas.length - 1) * FILA + NODO_ALTO };
}

function promedio(nodo, centroX) {
  const valores = nodo.previos.map((id) => centroX.get(id)).filter((valor) => valor !== undefined);
  return valores.length ? valores.reduce((suma, valor) => suma + valor, 0) / valores.length : 0;
}

function elementoSvg(etiqueta, atributos) {
  const elemento = document.createElementNS(SVG, etiqueta);
  Object.entries(atributos).forEach(([nombre, valor]) => elemento.setAttribute(nombre, valor));
  return elemento;
}

function flechas(nodos, pos, ancho, alto) {
  const svg = elementoSvg('svg', { width: ancho, height: alto, class: 'mapa__flechas', 'aria-hidden': 'true' });
  const marcador = elementoSvg('marker', {
    id: 'punta', viewBox: '0 0 10 10', refX: '9', refY: '5', markerWidth: '8', markerHeight: '8', orient: 'auto-start-reverse'
  });
  marcador.append(elementoSvg('path', { d: 'M0 0 10 5 0 10z', class: 'mapa__punta' }));
  const definiciones = elementoSvg('defs', {});
  definiciones.append(marcador);
  svg.append(definiciones);
  const porId = new Map(nodos.map((nodo) => [nodo.id, nodo]));
  nodos.forEach((nodo) => nodo.previos.forEach((previoId) => {
    const origen = pos.get(previoId);
    const destino = pos.get(nodo.id);
    const x1 = origen.x + NODO_ANCHO / 2;
    const y1 = origen.y + NODO_ALTO;
    const x2 = destino.x + NODO_ANCHO / 2;
    const y2 = destino.y - 4;
    const completo = porId.get(previoId).estado === 'COMPLETADO';
    svg.append(elementoSvg('path', {
      d: `M${x1} ${y1} C${x1} ${y1 + 40} ${x2} ${y2 - 40} ${x2} ${y2}`,
      class: completo ? 'mapa__flecha mapa__flecha--completa' : 'mapa__flecha',
      'marker-end': 'url(#punta)'
    }));
  }));
  return svg;
}

function detalleNodo(nodo) {
  if (nodo.estado === 'COMPLETADO') {
    return 'Completado';
  }
  if (nodo.estado === 'EN_CURSO') {
    return `${nodo.avance}% · ${nodo.leccionesHechas}/${nodo.totalLecciones}`;
  }
  if (nodo.estado === 'LISTO') {
    return 'Listo para empezar';
  }
  return `Falta: ${nodo.faltan[0]}${nodo.faltan.length > 1 ? ` +${nodo.faltan.length - 1}` : ''}`;
}

function tarjetaNodo(nodo, { posicion } = {}) {
  const boton = h('button', {
    type: 'button',
    class: `nodo nodo--${nodo.estado.toLowerCase()}${vista.seleccionado === nodo.id ? ' nodo--seleccionado' : ''}`,
    'aria-pressed': String(vista.seleccionado === nodo.id),
    'aria-label': `${nodo.titulo}: ${TEXTO_ESTADO[nodo.estado]}, ${nodo.avance}%`,
    onclick: () => {
      vista.seleccionado = nodo.id;
      pintar();
      if (window.matchMedia(VISTA_MOVIL).matches) {
        document.querySelector('.panel-curso')?.scrollIntoView({ behavior: 'smooth', block: 'start' });
      }
    }
  },
  h('span', { class: 'nodo__titulo' }, nodo.titulo),
  h('span', { class: 'nodo__pie' },
    h('span', { class: 'nodo__lecciones' }, `${nodo.totalLecciones} lecc.`),
    h('span', { class: 'nodo__detalle' }, detalleNodo(nodo))),
  barraAvance(nodo.avance, { etiqueta: `Avance de ${nodo.titulo}` }));
  if (posicion) {
    boton.style.setProperty('left', `${posicion.x}px`);
    boton.style.setProperty('top', `${posicion.y}px`);
  }
  return boton;
}

function mapa(nodos) {
  const filas = niveles(nodos);
  const { resultado, ancho, alto } = posiciones(filas);
  const lienzo = h('div', { class: 'mapa__lienzo' },
    flechas(nodos, resultado, ancho, alto),
    nodos.map((nodo) => tarjetaNodo(nodo, { posicion: resultado.get(nodo.id) })));
  lienzo.style.setProperty('width', `${ancho}px`);
  lienzo.style.setProperty('height', `${alto}px`);
  return h('div', { class: 'panel panel--sin-padding mapa', role: 'group', 'aria-label': 'Mapa de la ruta' }, lienzo);
}

function porNiveles(nodos) {
  return h('div', { class: 'niveles', 'aria-label': 'Cursos por nivel' },
    niveles(nodos).map((fila, indice) => h('section', { class: 'niveles__fila' },
      h('h2', { class: 'niveles__titulo' }, `Nivel ${indice + 1}`),
      fila.map((nodo) => tarjetaNodo(nodo)))));
}

async function quitarCurso(nodo) {
  const aceptado = await confirmar({
    titulo: `¿Quitar "${nodo.titulo}" de la ruta?`,
    mensaje: 'El curso y tu avance se quedan en el catálogo; solo deja de aparecer en este mapa.',
    textoConfirmar: 'Quitar'
  });
  if (!aceptado) {
    return;
  }
  try {
    vista.ruta = await api(`/rutas/${vista.ruta.id}/cursos/${nodo.id}`, { metodo: 'DELETE' });
    vista.seleccionado = vista.ruta.nodos[0]?.id ?? null;
    pintar();
  } catch (error) {
    avisar(mensajeError(error), true);
  }
}

function panelCurso(nodo) {
  if (!nodo) {
    return null;
  }
  const porId = new Map(vista.ruta.nodos.map((otro) => [otro.id, otro]));
  const definicion = (termino, valor) => [h('dt', {}, termino), h('dd', {}, valor || '—')];
  return h('aside', { class: 'panel panel-curso', 'aria-label': 'Curso seleccionado' },
    h('span', { class: `estado-curso estado-curso--${nodo.estado.toLowerCase()}` }, TEXTO_ESTADO[nodo.estado]),
    h('h2', {}, nodo.titulo),
    barraAvance(nodo.avance, { grande: true, etiqueta: `Avance de ${nodo.titulo}` }),
    h('span', { class: 'texto-tenue' }, `${nodo.leccionesHechas} de ${nodo.totalLecciones} lecciones`),
    h('dl', { class: 'panel-curso__datos' },
      definicion('Falta terminar', nodo.faltan.join(', ')),
      definicion('Desbloquea', nodo.desbloquea.map((id) => porId.get(id)?.titulo).join(', ')),
      definicion('Meta', textoMeta(nodo.meta)),
      definicion('También en', nodo.otrasRutas.join(', '))),
    nodo.siguiente && h('a', { class: 'panel-curso__siguiente', href: `leccion.html?id=${nodo.siguiente.id}` },
      h('span', { class: 'texto-tenue' }, nodo.estado === 'EN_CURSO' ? 'Siguiente lección' : 'Primera lección'),
      h('strong', {}, `${nodo.siguiente.numero} · ${nodo.siguiente.titulo}`)),
    h('div', { class: 'acciones-fila' },
      h('button', { type: 'button', class: 'boton boton--secundario boton--chico', onclick: () => quitarCurso(nodo) }, 'Quitar de la ruta'),
      h('a', { class: 'boton boton--azul boton--chico', href: `curso.html?id=${nodo.id}` }, 'Abrir curso')));
}

async function agregarCurso() {
  const catalogo = await api('/cursos');
  const enRuta = new Set(vista.ruta.nodos.map((nodo) => nodo.id));
  const disponibles = catalogo.filter((curso) => !enRuta.has(curso.id));
  if (disponibles.length === 0) {
    avisar('Todos los cursos del catálogo ya están en esta ruta. Importa uno nuevo desde la barra lateral.');
    return;
  }
  const datos = await abrirFormulario({
    titulo: 'Agregar curso a la ruta',
    subtitulo: vista.ruta.nombre,
    descripcion: 'Su lugar en el mapa sale de sus cursos previos.',
    campos: [{ nombre: 'cursoId', etiqueta: 'Curso', tipo: 'select', opciones: disponibles.map((curso) => ({ valor: curso.id, texto: curso.titulo })) }],
    textoConfirmar: 'Agregar'
  });
  if (!datos) {
    return;
  }
  try {
    vista.ruta = await api(`/rutas/${vista.ruta.id}/cursos`, { metodo: 'POST', cuerpo: { cursoId: Number(datos.cursoId) } });
    vista.seleccionado = Number(datos.cursoId);
    pintar();
  } catch (error) {
    avisar(mensajeError(error), true);
  }
}

async function editarRuta() {
  const ruta = vista.ruta;
  const datos = await abrirFormulario({
    titulo: 'Editar ruta',
    campos: [
      { nombre: 'nombre', etiqueta: 'Nombre', requerido: true, maximo: 120, valor: ruta.nombre },
      { nombre: 'descripcion', etiqueta: 'Descripción (opcional)', tipo: 'textarea', maximo: 500, filas: 2, valor: ruta.descripcion ?? '' },
      { nombre: 'meta', etiqueta: 'Meta (opcional)', tipo: 'date', valor: ruta.meta?.meta ?? '' }
    ]
  });
  if (!datos) {
    return;
  }
  try {
    await api(`/rutas/${ruta.id}`, {
      metodo: 'PUT',
      cuerpo: { nombre: datos.nombre, descripcion: datos.descripcion || null, meta: datos.meta || null }
    });
    window.location.reload();
  } catch (error) {
    avisar(mensajeError(error), true);
  }
}

async function eliminarRuta() {
  const aceptado = await confirmar({
    titulo: `¿Eliminar la ruta "${vista.ruta.nombre}"?`,
    mensaje: 'Los cursos y tu avance se quedan en el catálogo; solo se borra este mapa.',
    textoConfirmar: 'Eliminar ruta'
  });
  if (!aceptado) {
    return;
  }
  try {
    await api(`/rutas/${vista.ruta.id}`, { metodo: 'DELETE' });
    window.location.href = 'cursos.html';
  } catch (error) {
    avisar(mensajeError(error), true);
  }
}

function leyenda() {
  return h('ul', { class: 'leyenda-mapa', 'aria-label': 'Leyenda' },
    ['completado', 'en_curso', 'listo', 'pendiente'].map((estado) => h('li', {},
      h('span', { class: `leyenda-mapa__muestra nodo--${estado}`, 'aria-hidden': 'true' }), TEXTO_ESTADO[estado.toUpperCase()])),
    h('li', { class: 'texto-tenue' }, 'Las flechas sugieren el orden; puedes empezar cualquier curso.'));
}

function pintar() {
  const ruta = vista.ruta;
  const enCurso = ruta.nodos.filter((nodo) => nodo.estado === 'EN_CURSO').length;
  const seleccionado = ruta.nodos.find((nodo) => nodo.id === vista.seleccionado) ?? ruta.nodos[0] ?? null;
  vista.seleccionado = seleccionado?.id ?? null;
  reemplazar(vista.contenedor,
    h('header', { class: 'encabezado' },
      h('div', { class: 'encabezado__titulos' },
        h('span', { class: 'encabezado__ruta' }, `Ruta · ${ruta.nodos.length} cursos · ${enCurso} en curso`),
        h('h1', {}, ruta.nombre),
        ruta.descripcion && h('p', { class: 'texto-tenue encabezado__descripcion' }, ruta.descripcion),
        h('div', { class: 'encabezado__avance' },
          barraAvance(ruta.avance, { etiqueta: 'Avance de la ruta' }),
          h('span', { class: 'texto-tenue' }, textoMeta(ruta.meta) ?? 'Sin meta'))),
      h('div', { class: 'encabezado__acciones' },
        h('button', { type: 'button', class: 'boton boton--secundario', onclick: eliminarRuta }, 'Eliminar'),
        h('button', { type: 'button', class: 'boton boton--secundario', onclick: editarRuta }, 'Editar ruta'),
        h('button', { type: 'button', class: 'boton boton--primario', onclick: agregarCurso }, '+ Curso a la ruta'))),
    ruta.nodos.length === 0
      ? h('div', { class: 'panel vacio' }, 'Esta ruta aún no tiene cursos. Agrega uno del catálogo con «+ Curso a la ruta».')
      : [leyenda(),
        h('div', { class: 'ruta-cuerpo' },
          h('div', { class: 'ruta-cuerpo__mapa' }, mapa(ruta.nodos), porNiveles(ruta.nodos)),
          panelCurso(seleccionado))]);
}

async function iniciar() {
  const id = numeroParametro('id');
  await montarCursos({ activo: 'ruta', rutaId: id });
  vista.contenedor = document.getElementById('principal');
  try {
    vista.ruta = await api(`/rutas/${id}`);
  } catch (error) {
    reemplazar(vista.contenedor, h('p', { class: 'panel vacio' }, mensajeError(error)),
      h('a', { class: 'boton boton--secundario', href: 'cursos.html' }, 'Volver a cursos'));
    vista.contenedor.removeAttribute('aria-busy');
    return;
  }
  pintar();
  vista.contenedor.removeAttribute('aria-busy');
}

iniciar();
