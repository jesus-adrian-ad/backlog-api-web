/**
 * Detalle de un curso: lecciones agrupadas por sección con su estado, avance, siguiente lección, meta con el
 * ritmo necesario, cursos previos (editables) y los que desbloquea. Permite exportar, reimportar conservando el
 * avance y eliminar el curso.
 */
import { api, descargar } from './api.js';
import { TEXTO_ESTADO, claseMeta, importarPaquete, irAlResultado, montarCursos, textoMeta } from './cursos-comun.js';
import { abrirFormulario, confirmar, elegirVarios } from './dialogos.js';
import { TRAZOS, avisar, barraAvance, formatearInstante, h, icono, mensajeError, numeroParametro, reemplazar } from './dom.js';

const vista = { curso: null, contenedor: null };

function secciones(lecciones) {
  const grupos = [];
  lecciones.forEach((leccion) => {
    const nombre = leccion.seccion || 'Lecciones';
    const ultimo = grupos.at(-1);
    if (ultimo && ultimo.nombre === nombre) {
      ultimo.lecciones.push(leccion);
    } else {
      grupos.push({ nombre, lecciones: [leccion] });
    }
  });
  return grupos;
}

function filaLeccion(leccion, siguienteId) {
  const actual = leccion.id === siguienteId;
  return h('li', {},
    h('a', {
      class: `fila-leccion${leccion.completada ? ' fila-leccion--hecha' : ''}${actual ? ' fila-leccion--actual' : ''}`,
      href: `leccion.html?id=${leccion.id}`
    },
    h('span', { class: 'fila-leccion__marca', 'aria-hidden': 'true' }, leccion.completada ? '✓' : String(leccion.numero)),
    h('span', { class: 'fila-leccion__titulo' }, leccion.titulo,
      h('span', { class: 'solo-lectores' }, leccion.completada ? ' (completada)' : actual ? ' (siguiente)' : '')),
    actual && h('span', { class: 'chip-mini chip-mini--azul' }, 'Siguiente'),
    leccion.minutos && h('span', { class: 'texto-tenue fila-leccion__minutos' }, `${leccion.minutos} min`)));
}

function temario(curso) {
  return h('section', { class: 'panel temario', 'aria-labelledby': 'temario-titulo' },
    h('h2', { id: 'temario-titulo', class: 'solo-lectores' }, 'Temario'),
    secciones(curso.lecciones).map((grupo) => {
      const hechas = grupo.lecciones.filter((leccion) => leccion.completada).length;
      return h('div', { class: 'temario__seccion' },
        h('div', { class: 'temario__cabecera' },
          h('h3', {}, grupo.nombre),
          h('span', { class: 'texto-tenue' }, `${hechas}/${grupo.lecciones.length}`)),
        h('ol', { class: 'temario__lista' }, grupo.lecciones.map((leccion) => filaLeccion(leccion, curso.siguiente?.id))));
    }));
}

async function editarMeta() {
  const datos = await abrirFormulario({
    titulo: 'Meta del curso',
    subtitulo: vista.curso.titulo,
    descripcion: 'Deja la fecha vacía para quitar la meta.',
    campos: [{ nombre: 'meta', etiqueta: 'Terminar a más tardar el', tipo: 'date', valor: vista.curso.meta?.meta ?? '' }]
  });
  if (!datos) {
    return;
  }
  try {
    vista.curso = await api(`/cursos/${vista.curso.id}/meta`, { metodo: 'PUT', cuerpo: { meta: datos.meta || null } });
    pintar();
  } catch (error) {
    avisar(mensajeError(error), true);
  }
}

async function editarPrevios() {
  const catalogo = await api('/cursos');
  const actuales = new Set(vista.curso.previos.map((previo) => previo.id));
  const elegidos = await elegirVarios({
    titulo: 'Cursos previos',
    subtitulo: vista.curso.titulo,
    descripcion: 'Son una sugerencia de orden: ubican el curso en el mapa de cada ruta, pero no bloquean nada.',
    opciones: catalogo.filter((curso) => curso.id !== vista.curso.id)
      .map((curso) => ({ valor: curso.id, texto: curso.titulo, marcada: actuales.has(curso.id) }))
  });
  if (!elegidos) {
    return;
  }
  try {
    vista.curso = await api(`/cursos/${vista.curso.id}/previos`, { metodo: 'PUT', cuerpo: { cursoIds: elegidos.map(Number) } });
    pintar();
  } catch (error) {
    avisar(mensajeError(error), true);
  }
}

async function eliminar() {
  const aceptado = await confirmar({
    titulo: `¿Eliminar "${vista.curso.titulo}"?`,
    mensaje: 'Se borran sus lecciones y tu avance, y sale de todas las rutas. Tus notas se conservan sin vínculo. Exporta el curso antes si quieres respaldarlo.',
    textoConfirmar: 'Eliminar curso'
  });
  if (!aceptado) {
    return;
  }
  try {
    await api(`/cursos/${vista.curso.id}`, { metodo: 'DELETE' });
    window.location.href = 'cursos.html';
  } catch (error) {
    avisar(mensajeError(error), true);
  }
}

async function exportar() {
  try {
    await descargar(`/cursos/${vista.curso.id}/exportar`, `${vista.curso.slug}-v${vista.curso.version}.zip`);
  } catch (error) {
    avisar(mensajeError(error), true);
  }
}

function enlacesCursos(cursos, vacio) {
  return cursos.length === 0
    ? h('span', { class: 'texto-tenue' }, vacio)
    : h('span', { class: 'lista-cursos' }, cursos.map((curso) => h('a', {
      class: curso.completo ? 'chip-curso chip-curso--completo' : 'chip-curso',
      href: `curso.html?id=${curso.id}`
    }, curso.completo ? '✓ ' : '', curso.titulo)));
}

function lateralDerecho(curso) {
  return h('div', { class: 'curso-lado' },
    h('section', { class: 'panel', 'aria-labelledby': 'avance-titulo' },
      h('h2', { id: 'avance-titulo', class: 'panel__titulo' }, 'Tu avance'),
      h('span', { class: 'cifra' }, `${curso.avance}%`),
      barraAvance(curso.avance, { grande: true, etiqueta: 'Avance del curso' }),
      h('span', { class: 'texto-tenue' }, `${curso.leccionesHechas} de ${curso.totalLecciones} lecciones`),
      curso.siguiente && h('a', { class: 'boton boton--primario boton--bloque', href: `leccion.html?id=${curso.siguiente.id}` },
        curso.leccionesHechas === 0 ? 'Empezar curso' : `Continuar: ${curso.siguiente.numero} · ${curso.siguiente.titulo}`)),
    h('section', { class: 'panel', 'aria-labelledby': 'meta-titulo' },
      h('div', { class: 'seccion-titulo' },
        h('h2', { id: 'meta-titulo', class: 'panel__titulo' }, 'Meta'),
        h('button', { type: 'button', class: 'boton-enlace', onclick: editarMeta }, curso.meta ? 'Cambiar' : '+ Poner meta')),
      curso.meta
        ? h('p', { class: claseMeta(curso.meta) }, textoMeta(curso.meta))
        : h('p', { class: 'texto-tenue' }, 'Sin fecha meta.')),
    h('section', { class: 'panel', 'aria-labelledby': 'relaciones-titulo' },
      h('h2', { id: 'relaciones-titulo', class: 'panel__titulo' }, 'Orden sugerido'),
      h('dl', { class: 'panel-curso__datos' },
        h('dt', {}, 'Cursos previos'),
        h('dd', {}, enlacesCursos(curso.previos, 'Ninguno'),
          h('button', { type: 'button', class: 'boton-enlace', onclick: editarPrevios }, 'Editar')),
        h('dt', {}, 'Desbloquea'),
        h('dd', {}, enlacesCursos(curso.desbloquea, 'Ninguno')),
        h('dt', {}, 'Rutas'),
        h('dd', {}, curso.rutas.length === 0
          ? h('span', { class: 'texto-tenue' }, 'En ninguna ruta')
          : h('span', { class: 'lista-cursos' }, curso.rutas.map((ruta) => h('a', { class: 'chip-curso', href: `ruta.html?id=${ruta.id}` }, ruta.nombre)))))));
}

function pintar() {
  const curso = vista.curso;
  reemplazar(vista.contenedor,
    h('header', { class: 'encabezado' },
      h('div', { class: 'encabezado__titulos' },
        h('span', { class: 'encabezado__ruta' },
          h('a', { href: 'cursos.html' }, 'Cursos'), ` / v${curso.version} · importado ${formatearInstante(curso.importadoEn)}`),
        h('h1', {}, curso.titulo),
        h('span', { class: `estado-curso estado-curso--${curso.estado.toLowerCase()}` }, TEXTO_ESTADO[curso.estado]),
        curso.descripcion && h('p', { class: 'texto-tenue encabezado__descripcion' }, curso.descripcion)),
      h('div', { class: 'encabezado__acciones' },
        h('button', { type: 'button', class: 'boton boton--secundario', onclick: eliminar }, 'Eliminar'),
        h('button', { type: 'button', class: 'boton boton--secundario', onclick: () => importarPaquete(reimportado) },
          icono(TRAZOS.subir, 16), 'Reimportar'),
        h('button', { type: 'button', class: 'boton boton--secundario', onclick: exportar }, icono(TRAZOS.descargar, 16), 'Exportar .zip'))),
    h('div', { class: 'curso-cuerpo' }, temario(curso), lateralDerecho(curso)));
  document.title = `${curso.titulo} · YiSoft Core`;
}

function reimportado(resultado) {
  if (!resultado.ruta && resultado.cursos[0].curso.id === vista.curso.id) {
    cargar();
  } else {
    irAlResultado(resultado);
  }
}

async function cargar() {
  vista.curso = await api(`/cursos/${vista.curso?.id ?? numeroParametro('id')}`);
  pintar();
}

async function iniciar() {
  await montarCursos({ activo: 'curso' });
  vista.contenedor = document.getElementById('principal');
  try {
    await cargar();
  } catch (error) {
    reemplazar(vista.contenedor, h('p', { class: 'panel vacio' }, mensajeError(error)),
      h('a', { class: 'boton boton--secundario', href: 'cursos.html' }, 'Volver a cursos'));
  }
  vista.contenedor.removeAttribute('aria-busy');
}

iniciar();
