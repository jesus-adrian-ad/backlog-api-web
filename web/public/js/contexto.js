/**
 * Contexto de navegación compartido por la lista y el tablero: espacio o proyecto seleccionado,
 * filtros leídos de la URL (con la vista de pendientes o hechas), encabezado con selector de vista y acciones sobre el proyecto.
 */
import { api, consulta } from './api.js';
import { confirmar } from './dialogos.js';
import { avisar, h, mensajeError, numeroParametro, parametrosUrl } from './dom.js';
import { buscarProyecto } from './layout.js';

export function leerFiltros() {
  const parametros = parametrosUrl();
  const estado = parametros.getAll('estado');
  const vista = parametros.get('vista') === 'hechas' || estado.includes('HECHO') ? 'hechas' : 'pendientes';
  return {
    vista,
    espacioId: numeroParametro('espacioId'),
    proyectoId: numeroParametro('proyectoId'),
    estado: vista === 'hechas' ? [] : estado,
    prioridad: parametros.get('prioridad') ?? '',
    tipo: parametros.get('tipo') ?? '',
    etiquetaId: numeroParametro('etiquetaId'),
    q: parametros.get('q') ?? '',
    incluirArchivados: parametros.get('incluirArchivados') === 'true',
    orden: parametros.get('orden') ?? (vista === 'hechas' ? 'TERMINADO' : 'COMPROMISO'),
    pagina: numeroParametro('pagina') ?? 0
  };
}

export function navegar(pagina, filtros) {
  window.location.href = `${pagina}${consulta(filtros)}`;
}

export async function resolverAmbito(filtros, app) {
  if (filtros.proyectoId) {
    const proyecto = buscarProyecto(app.proyectosPorEspacio, filtros.proyectoId)
      ?? await api(`/proyectos/${filtros.proyectoId}`);
    const espacio = app.espacios.find((item) => item.id === proyecto.espacioId);
    return { proyecto, espacio, titulo: proyecto.nombre, ruta: `${espacio?.nombre ?? 'Espacio archivado'} / Proyecto` };
  }
  if (filtros.espacioId) {
    const espacio = app.espacios.find((item) => item.id === filtros.espacioId);
    return { espacio, titulo: espacio?.nombre ?? 'Espacio archivado', ruta: 'Espacio' };
  }
  return { titulo: 'Todos los ítems', ruta: 'Todos los espacios' };
}

function selectorVista(vistaActual, filtros) {
  const base = { espacioId: filtros.espacioId, proyectoId: filtros.proyectoId };
  return h('div', { class: 'selector-vista', role: 'group', 'aria-label': 'Vista' },
    h('a', { href: `items.html${consulta(base)}`, 'aria-current': vistaActual === 'items' ? 'page' : null }, 'Lista'),
    h('a', { href: `tablero.html${consulta(base)}`, 'aria-current': vistaActual === 'tablero' ? 'page' : null }, 'Tablero'));
}

async function archivarProyecto(proyecto) {
  const aceptado = await confirmar({
    titulo: `¿Archivar "${proyecto.nombre}"?`,
    mensaje: 'Sus ítems dejarán de aparecer en listas y tableros. Puedes restaurarlo desde Administrar espacios.',
    textoConfirmar: 'Archivar'
  });
  if (!aceptado) {
    return;
  }
  try {
    await api(`/proyectos/${proyecto.id}`, { metodo: 'DELETE' });
    window.location.href = `items.html?espacioId=${proyecto.espacioId}`;
  } catch (error) {
    avisar(mensajeError(error), true);
  }
}

export function encabezado(vista, ambito, filtros) {
  const nuevo = ambito.proyecto
    ? `item.html?proyectoId=${ambito.proyecto.id}`
    : `item.html${consulta({ espacioId: filtros.espacioId })}`;
  return h('header', { class: 'encabezado' },
    h('div', { class: 'encabezado__titulos' },
      h('span', { class: 'encabezado__ruta' }, ambito.ruta),
      h('h1', {}, ambito.titulo)),
    h('div', { class: 'encabezado__acciones' },
      selectorVista(vista, filtros),
      ambito.proyecto && !ambito.proyecto.archivado && h('button', {
        type: 'button',
        class: 'boton boton--secundario',
        onclick: () => archivarProyecto(ambito.proyecto)
      }, 'Archivar proyecto'),
      h('a', { class: 'boton boton--primario', href: nuevo }, '+ Nuevo ítem')));
}
