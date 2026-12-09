/**
 * Vista lista del backlog con pestañas de pendientes y hechas. Los pendientes se filtran por uno o varios
 * estados; las hechas se ordenan por fecha de término. Comparten filtros de prioridad, tipo, etiqueta y texto,
 * orden y paginación, y funcionan para todos los ítems, un espacio o un proyecto según la URL.
 */
import { api, consulta } from './api.js';
import {
  ESTADOS_PENDIENTES, PRIORIDADES, TEXTO, TIPOS, etiquetaVisual, fechaCompromiso, formatearDiaDeInstante, h, horas,
  barraAvance, pildoraEstado, pildoraPrioridad, reemplazar
} from './dom.js';
import { encabezado, leerFiltros, navegar, resolverAmbito } from './contexto.js';
import { montarApp } from './layout.js';

const TAMANO_PAGINA = 25;
const ORDENES = [['COMPROMISO', 'Fecha compromiso'], ['PRIORIDAD', 'Prioridad'], ['ACTUALIZADO', 'Actualizado']];
const ORDENES_HECHAS = [['TERMINADO', 'Fecha de término'], ...ORDENES];

function consultaApi(filtros, vista, tamano) {
  const pendientes = filtros.estado.length > 0 ? filtros.estado : ESTADOS_PENDIENTES;
  return consulta({ ...filtros, vista: null, estado: vista === 'hechas' ? ['HECHO'] : pendientes, tamano });
}

async function contarTotales(filtros, pagina) {
  const sinEstados = { ...filtros, estado: [], pagina: 0 };
  const contar = async (vista) => {
    if (vista === filtros.vista && filtros.estado.length === 0) {
      return pagina.totalElementos;
    }
    return (await api(`/items${consultaApi(sinEstados, vista, 1)}`)).totalElementos;
  };
  const [pendientes, hechas] = await Promise.all([contar('pendientes'), contar('hechas')]);
  return { pendientes, hechas };
}

function pestanas(filtros, totales) {
  const pestana = (vista, texto) => h('a', {
    href: `items.html${consulta({ ...filtros, vista: vista === 'hechas' ? 'hechas' : null, estado: [], orden: null,
      pagina: 0 })}`,
    'aria-current': filtros.vista === vista ? 'page' : null
  }, texto, h('span', { class: 'contador' }, totales[vista]));
  return h('nav', { class: 'pestanas', 'aria-label': 'Pendientes o hechas' },
    pestana('pendientes', 'Pendientes'),
    pestana('hechas', 'Hechas'));
}

function chipsEstado(filtros) {
  const alternar = (estado) => {
    const seleccion = filtros.estado.includes(estado)
      ? filtros.estado.filter((actual) => actual !== estado)
      : [...filtros.estado, estado];
    return seleccion.length === ESTADOS_PENDIENTES.length ? [] : seleccion;
  };
  const chip = (texto, activo, estado) => h('button', {
    type: 'button',
    class: 'chip',
    'aria-pressed': String(activo),
    onclick: () => navegar('items.html', { ...filtros, estado, pagina: 0 })
  }, texto);
  return h('div', { class: 'chips', role: 'group', 'aria-label': 'Filtrar por estado (puedes elegir varios)' },
    chip('Todos', filtros.estado.length === 0, []),
    ESTADOS_PENDIENTES.map((estado) => chip(TEXTO[estado], filtros.estado.includes(estado), alternar(estado))));
}

function selector(nombre, etiqueta, opciones, valor) {
  const control = h('select', { name: nombre },
    opciones.map(([clave, texto]) => h('option', { value: clave }, texto)));
  control.value = String(valor ?? '');
  return h('label', { class: 'campo' }, etiqueta, control);
}

function formularioFiltros(filtros, etiquetas) {
  const busqueda = h('input', { type: 'search', name: 'q', maxlength: 100, placeholder: 'Buscar por título…' });
  busqueda.value = filtros.q;
  const archivados = h('input', { type: 'checkbox', name: 'incluirArchivados', value: 'true' });
  archivados.checked = filtros.incluirArchivados;
  const formulario = h('form', { class: 'panel filtros', role: 'search' },
    h('label', { class: 'campo campo--busqueda' }, 'Buscar', busqueda),
    selector('prioridad', 'Prioridad', [['', 'Todas'], ...PRIORIDADES.map((p) => [p, TEXTO[p]])], filtros.prioridad),
    selector('tipo', 'Tipo', [['', 'Todos'], ...TIPOS.map((t) => [t, TEXTO[t]])], filtros.tipo),
    selector('etiquetaId', 'Etiqueta', [['', 'Todas'], ...etiquetas.map((e) => [e.id, e.nombre])], filtros.etiquetaId),
    selector('orden', 'Ordenar por', filtros.vista === 'hechas' ? ORDENES_HECHAS : ORDENES, filtros.orden),
    h('label', { class: 'casilla' }, archivados, 'Mostrar archivados'),
    h('button', { type: 'submit', class: 'boton boton--secundario' }, 'Aplicar'));
  const aplicar = () => {
    const datos = new FormData(formulario);
    navegar('items.html', {
      ...filtros,
      q: datos.get('q').trim(),
      prioridad: datos.get('prioridad'),
      tipo: datos.get('tipo'),
      etiquetaId: datos.get('etiquetaId'),
      orden: datos.get('orden'),
      incluirArchivados: datos.get('incluirArchivados') === 'true',
      pagina: 0
    });
  };
  formulario.addEventListener('submit', (evento) => {
    evento.preventDefault();
    aplicar();
  });
  formulario.addEventListener('change', (evento) => {
    if (evento.target.name !== 'q') {
      aplicar();
    }
  });
  return formulario;
}

function tabla(pagina, mostrarProyecto, hechas) {
  if (pagina.contenido.length === 0) {
    const mensaje = hechas ? 'Aún no hay ítems hechos con estos filtros.' : 'No hay ítems pendientes con estos filtros.';
    return h('div', { class: 'panel' }, h('p', { class: 'vacio' }, mensaje));
  }
  const encabezados = ['Título', mostrarProyecto && 'Proyecto', 'Tipo', hechas ? 'Terminado' : 'Estado', 'Prioridad',
    'Etiquetas', 'Est.', 'Avance', 'Compromiso'].filter(Boolean);
  return h('div', { class: 'panel panel--sin-padding tabla-contenedor' },
    h('table', { class: 'tabla' },
      h('thead', {}, h('tr', {}, encabezados.map((texto) => h('th', { scope: 'col' }, texto)))),
      h('tbody', {}, pagina.contenido.map((item) => h('tr', { class: item.archivado ? 'archivado' : null },
        h('td', {}, h('a', { href: `item.html?id=${item.id}` }, item.titulo)),
        mostrarProyecto && h('td', { class: 'texto-tenue' }, `${item.espacioNombre} · ${item.proyectoNombre}`),
        h('td', {}, TEXTO[item.tipo]),
        h('td', {}, hechas ? formatearDiaDeInstante(item.hechoEn) : pildoraEstado(item.estado)),
        h('td', {}, pildoraPrioridad(item.prioridad)),
        h('td', {}, h('span', { class: 'chips' }, item.etiquetas.map(etiquetaVisual))),
        h('td', {}, horas(item.estimacionHoras)),
        h('td', { class: 'tabla__avance' }, barraAvance(item.avance, { ajustado: item.avanceAjustado })),
        h('td', {}, fechaCompromiso(item)))))));
}

function paginacion(pagina, filtros) {
  const desde = pagina.totalElementos === 0 ? 0 : pagina.pagina * pagina.tamano + 1;
  const hasta = pagina.pagina * pagina.tamano + pagina.contenido.length;
  return h('nav', { class: 'paginacion', 'aria-label': 'Paginación' },
    h('span', {}, `Mostrando ${desde}–${hasta} de ${pagina.totalElementos} ítems`),
    h('span', { class: 'paginacion__botones' },
      h('button', {
        type: 'button', class: 'boton boton--secundario boton--chico', disabled: pagina.pagina === 0,
        onclick: () => navegar('items.html', { ...filtros, pagina: pagina.pagina - 1 })
      }, 'Anterior'),
      h('button', {
        type: 'button', class: 'boton boton--secundario boton--chico', disabled: pagina.pagina + 1 >= pagina.totalPaginas,
        onclick: () => navegar('items.html', { ...filtros, pagina: pagina.pagina + 1 })
      }, 'Siguiente')));
}

async function iniciar() {
  const principal = document.getElementById('principal');
  const filtros = leerFiltros();
  const app = await montarApp({ activo: 'items', espacioId: filtros.espacioId, proyectoId: filtros.proyectoId });
  const [ambito, etiquetas, pagina] = await Promise.all([
    resolverAmbito(filtros, app),
    api('/etiquetas'),
    api(`/items${consultaApi(filtros, filtros.vista, TAMANO_PAGINA)}`)
  ]);
  const totales = await contarTotales(filtros, pagina);
  const hechas = filtros.vista === 'hechas';
  reemplazar(principal,
    encabezado('items', ambito, filtros),
    pestanas(filtros, totales),
    !hechas && chipsEstado(filtros),
    formularioFiltros(filtros, etiquetas),
    tabla(pagina, !filtros.proyectoId, hechas),
    paginacion(pagina, filtros));
  principal.removeAttribute('aria-busy');
}

iniciar();
