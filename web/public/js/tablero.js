/**
 * Tablero kanban por estado. Una tarjeta se puede mover a cualquier estado; regresarla o bloquearla
 * pide una justificación que queda en la bitácora del ítem y se muestra en la tarjeta.
 */
import { api, consulta } from './api.js';
import { pedirJustificacion } from './dialogos.js';
import {
  ESTADOS, TEXTO, avisar, etiquetaVisual, fechaCompromiso, h, horas, mensajeError, pildoraPrioridad, punto,
  reemplazar, requiereJustificacion
} from './dom.js';
import { encabezado, leerFiltros, resolverAmbito } from './contexto.js';
import { montarApp } from './layout.js';

const COLOR_ESTADO = { BACKLOG: '#8FA3AF', EN_PROGRESO: '#1B4965', BLOQUEADO: '#E08A2E', HECHO: '#2EC486' };
const MAXIMO_ITEMS = 500;

let estadoVista = { items: [], menuAbierto: null, mostrarProyecto: true, filtros: null, contenedor: null };

async function mover(item, destino) {
  let justificacion = null;
  if (requiereJustificacion(item.estado, destino)) {
    justificacion = await pedirJustificacion({
      transicion: `${TEXTO[item.estado]} → ${TEXTO[destino]}`,
      aBloqueado: destino === 'BLOQUEADO',
      contexto: item.titulo
    });
    if (!justificacion) {
      return;
    }
  }
  try {
    await api(`/items/${item.id}/estado`, { metodo: 'PATCH', cuerpo: { estado: destino, justificacion } });
    avisar(`"${item.titulo}" pasó a ${TEXTO[destino]}`);
    await cargar();
  } catch (error) {
    avisar(mensajeError(error), true);
  }
}

function nota(item) {
  if (!item.motivoEstado) {
    return null;
  }
  const esBloqueo = item.estado === 'BLOQUEADO';
  return h('div', { class: esBloqueo ? 'nota nota--bloqueo' : 'nota nota--regreso' },
    h('strong', {}, esBloqueo ? 'Motivo del bloqueo' : 'Regresado'),
    item.motivoEstado);
}

function menuMover(item) {
  return h('div', { class: 'menu-mover', role: 'menu', 'aria-label': `Mover "${item.titulo}"` },
    ESTADOS.filter((estado) => estado !== item.estado).map((destino) => h('button', {
      type: 'button',
      role: 'menuitem',
      onclick: () => {
        estadoVista.menuAbierto = null;
        pintar();
        mover(item, destino);
      }
    },
    punto(COLOR_ESTADO[destino]),
    TEXTO[destino],
    requiereJustificacion(item.estado, destino) && h('small', {}, 'pide motivo'))));
}

function tarjeta(item) {
  const abierto = estadoVista.menuAbierto === item.id;
  return h('article', { class: 'tarjeta-item' },
    h('div', { class: 'tarjeta-item__meta' },
      h('span', { class: 'tarjeta-item__tipo' }, TEXTO[item.tipo]),
      pildoraPrioridad(item.prioridad)),
    h('a', { class: 'tarjeta-item__titulo', href: `item.html?id=${item.id}` }, item.titulo),
    estadoVista.mostrarProyecto && h('span', { class: 'texto-tenue' }, `${item.espacioNombre} · ${item.proyectoNombre}`),
    item.etiquetas.length > 0 && h('div', { class: 'chips' }, item.etiquetas.map(etiquetaVisual)),
    nota(item),
    h('div', { class: 'tarjeta-item__pie' },
      item.checklistTotal > 0 && h('span', {}, `${item.checklistHechos}/${item.checklistTotal}`),
      item.estimacionHoras !== null && h('span', {}, horas(item.estimacionHoras)),
      fechaCompromiso(item),
      h('button', {
        type: 'button',
        class: 'boton boton--secundario boton--chico',
        'aria-expanded': String(abierto),
        onclick: () => {
          estadoVista.menuAbierto = abierto ? null : item.id;
          pintar();
        }
      }, 'Mover a ▾')),
    abierto && menuMover(item));
}

function columna(estado, nuevoItem) {
  const items = estadoVista.items.filter((item) => item.estado === estado);
  return h('section', { class: 'columna', 'aria-label': TEXTO[estado] },
    h('div', { class: 'columna__cabecera' },
      punto(COLOR_ESTADO[estado]),
      h('h2', {}, TEXTO[estado]),
      h('span', { class: 'contador' }, items.length)),
    items.map(tarjeta),
    estado === 'BACKLOG' && h('a', { class: 'boton boton--secundario boton--chico', href: nuevoItem }, '+ Nuevo ítem'));
}

function pintar() {
  const nuevoItem = estadoVista.filtros.proyectoId
    ? `item.html?proyectoId=${estadoVista.filtros.proyectoId}`
    : `item.html${consulta({ espacioId: estadoVista.filtros.espacioId })}`;
  reemplazar(estadoVista.contenedor,
    h('div', { class: 'tablero' }, ESTADOS.map((estado) => columna(estado, nuevoItem))));
}

async function cargar() {
  const { espacioId, proyectoId, prioridad, tipo, etiquetaId, q } = estadoVista.filtros;
  const pagina = await api(`/items${consulta({
    espacioId, proyectoId, prioridad, tipo, etiquetaId, q, orden: 'PRIORIDAD', tamano: MAXIMO_ITEMS
  })}`);
  estadoVista.items = pagina.contenido;
  pintar();
}

async function iniciar() {
  const principal = document.getElementById('principal');
  const filtros = leerFiltros();
  const app = await montarApp({ activo: 'tablero', espacioId: filtros.espacioId, proyectoId: filtros.proyectoId });
  const ambito = await resolverAmbito(filtros, app);
  estadoVista = {
    items: [],
    menuAbierto: null,
    mostrarProyecto: !filtros.proyectoId,
    filtros,
    contenedor: h('div', { class: 'tablero-contenedor' })
  };
  reemplazar(principal,
    encabezado('tablero', ambito, filtros),
    h('p', { class: 'texto-tenue' },
      'Usa «Mover a» para cambiar el estado. Regresar una tarjeta o bloquearla pide una justificación, '
      + 'que queda como comentario del ítem.'),
    estadoVista.contenedor);
  await cargar();
  principal.removeAttribute('aria-busy');
}

iniciar();
