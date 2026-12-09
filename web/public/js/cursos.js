/**
 * Inicio del módulo de cursos: continuar donde te quedaste, rutas con su avance, metas próximas con el ritmo
 * necesario y catálogo de cursos propios con importación de paquetes .zip.
 */
import { api } from './api.js';
import { TEXTO_ESTADO, claseMeta, crearRuta, importarCurso, montarCursos, textoMeta } from './cursos-comun.js';
import { barraAvance, h, reemplazar } from './dom.js';

const MAXIMO_CONTINUAR = 3;

function continuar(cursos) {
  const enCurso = cursos.filter((curso) => curso.estado === 'EN_CURSO')
    .sort((a, b) => (b.ultimaActividad ?? '').localeCompare(a.ultimaActividad ?? ''));
  const listos = cursos.filter((curso) => curso.estado === 'LISTO');
  const sugeridos = [...enCurso, ...listos].slice(0, MAXIMO_CONTINUAR);
  if (sugeridos.length === 0) {
    return null;
  }
  return h('section', { class: 'cursos-seccion', 'aria-labelledby': 'continuar-titulo' },
    h('h2', { id: 'continuar-titulo' }, 'Continúa donde te quedaste'),
    h('div', { class: 'rejilla-cursos' }, sugeridos.map((curso) => h('a', {
      class: 'panel tarjeta-curso',
      href: curso.siguiente ? `leccion.html?id=${curso.siguiente.id}` : `curso.html?id=${curso.id}`
    },
    h('span', { class: 'tarjeta-curso__meta' },
      h('span', {}, `${curso.leccionesHechas} de ${curso.totalLecciones} lecciones`),
      curso.rutas[0] && h('span', {}, curso.rutas[0].nombre)),
    h('span', { class: 'tarjeta-curso__titulo' }, curso.titulo),
    barraAvance(curso.avance, { etiqueta: `Avance de ${curso.titulo}` }),
    curso.siguiente && h('span', { class: 'tarjeta-curso__siguiente' },
      curso.estado === 'LISTO' ? 'Empieza: ' : 'Siguiente: ', h('strong', {}, `${curso.siguiente.numero} · ${curso.siguiente.titulo}`))))));
}

function rutas(lista) {
  return h('section', { class: 'cursos-seccion', 'aria-labelledby': 'rutas-titulo' },
    h('div', { class: 'seccion-titulo' },
      h('h2', { id: 'rutas-titulo' }, 'Rutas'),
      h('button', { type: 'button', class: 'boton boton--secundario boton--chico', onclick: crearRuta }, '+ Nueva ruta')),
    lista.length === 0
      ? h('p', { class: 'panel vacio' }, 'Crea una ruta para ordenar tus cursos en un mapa.')
      : lista.map((ruta) => h('a', { class: 'panel fila-ruta', href: `ruta.html?id=${ruta.id}` },
        h('span', { class: 'fila-ruta__nombre' },
          h('strong', {}, ruta.nombre),
          h('span', { class: 'texto-tenue' }, `${ruta.cursos} cursos · ${ruta.completados} completados · ${ruta.enCurso} en curso`)),
        barraAvance(ruta.avance, { etiqueta: `Avance de ${ruta.nombre}` }),
        h('span', { class: 'texto-tenue fila-ruta__meta' }, textoMeta(ruta.meta) ?? 'Sin meta'))));
}

function metas(cursos, listaRutas) {
  const conMeta = [
    ...cursos.filter((curso) => curso.meta && curso.meta.leccionesRestantes > 0)
      .map((curso) => ({ nombre: curso.titulo, meta: curso.meta, destino: `curso.html?id=${curso.id}` })),
    ...listaRutas.filter((ruta) => ruta.meta && ruta.meta.leccionesRestantes > 0)
      .map((ruta) => ({ nombre: `Ruta · ${ruta.nombre}`, meta: ruta.meta, destino: `ruta.html?id=${ruta.id}` }))
  ].sort((a, b) => a.meta.meta.localeCompare(b.meta.meta));
  return h('section', { class: 'panel cursos-seccion', 'aria-labelledby': 'metas-titulo' },
    h('h2', { id: 'metas-titulo' }, 'Metas próximas'),
    conMeta.length === 0
      ? h('p', { class: 'texto-tenue' }, 'Ponle fecha meta a un curso o ruta para ver aquí tu ritmo.')
      : conMeta.map((elemento) => h('a', { class: claseMeta(elemento.meta), href: elemento.destino },
        h('strong', {}, elemento.nombre),
        h('span', {}, textoMeta(elemento.meta)))));
}

function catalogo(cursos, recargar) {
  return h('section', { class: 'panel panel--sin-padding cursos-seccion', id: 'catalogo', 'aria-labelledby': 'catalogo-titulo' },
    h('div', { class: 'seccion-titulo catalogo__cabecera' },
      h('h2', { id: 'catalogo-titulo' }, 'Catálogo de cursos'),
      h('button', { type: 'button', class: 'boton boton--primario boton--chico', onclick: () => importarCurso(recargar) },
        'Importar curso (.zip)')),
    cursos.length === 0
      ? h('p', { class: 'vacio catalogo__vacio' }, 'Aún no tienes cursos. Importa el paquete .zip del primero.')
      : h('div', { class: 'tabla-contenedor' },
        h('table', { class: 'tabla tabla--catalogo' },
          h('thead', {}, h('tr', {}, ['Curso', 'Lecciones', 'Estado', 'Rutas', 'Avance', 'Meta']
            .map((titulo) => h('th', { scope: 'col' }, titulo)))),
          h('tbody', {}, cursos.map((curso) => h('tr', {},
            h('td', {}, h('a', { class: 'tabla__titulo', href: `curso.html?id=${curso.id}` }, curso.titulo),
              h('span', { class: 'texto-tenue tabla__version' }, `v${curso.version}`)),
            h('td', {}, curso.totalLecciones),
            h('td', {}, h('span', { class: `estado-curso estado-curso--${curso.estado.toLowerCase()}` }, TEXTO_ESTADO[curso.estado])),
            h('td', {}, curso.rutas.map((ruta) => ruta.nombre).join(', ') || '—'),
            h('td', { class: 'tabla__avance' }, barraAvance(curso.avance)),
            h('td', {}, curso.meta ? textoMeta(curso.meta).replace(/ · .*/, '') : '—')))))));
}

async function pintar() {
  const principal = document.getElementById('principal');
  const [cursos, listaRutas] = await Promise.all([api('/cursos'), api('/rutas')]);
  const enCurso = cursos.filter((curso) => curso.estado === 'EN_CURSO').length;
  reemplazar(principal,
    h('header', { class: 'encabezado' },
      h('div', { class: 'encabezado__titulos' },
        h('h1', {}, 'Cursos'),
        h('span', { class: 'encabezado__ruta' },
          `${listaRutas.length} ${listaRutas.length === 1 ? 'ruta' : 'rutas'} · ${cursos.length} ${cursos.length === 1 ? 'curso' : 'cursos'} · ${enCurso} en curso`))),
    continuar(cursos),
    h('div', { class: 'dos-columnas dos-columnas--cursos' }, rutas(listaRutas), metas(cursos, listaRutas)),
    catalogo(cursos, () => window.location.reload()));
  principal.removeAttribute('aria-busy');
}

async function iniciar() {
  await montarCursos({ activo: 'inicio' });
  await pintar();
  if (window.location.hash === '#catalogo') {
    document.getElementById('catalogo')?.scrollIntoView();
  }
}

iniciar();
