/**
 * Tablero kanban por estado. Una tarjeta se puede mover a cualquier estado; regresarla o bloquearla
 * pide una justificación que queda en la bitácora del ítem y se muestra en la tarjeta. La columna Hecho
 * solo muestra lo terminado en los últimos días; el resto vive en la pestaña Hechas de la lista.
 */
import { api, consulta } from './api.js';
import { pedirJustificacion } from './dialogos.js';
import {
  ESTADOS, ESTADOS_PENDIENTES, barraAvance, TEXTO, avisar, etiquetaVisual, fechaCompromiso, fechaLocal, formatearDiaDeInstante, h,
  horas, mensajeError, pildoraPrioridad, punto, reemplazar, requiereJustificacion
} from './dom.js';
import { encabezado, leerFiltros, resolverAmbito } from './contexto.js';
import { montarApp } from './layout.js';

const COLOR_ESTADO = { BACKLOG: '#8FA3AF', EN_PROGRESO: '#1B4965', BLOQUEADO: '#E08A2E', HECHO: '#2EC486' };
const MAXIMO_ITEMS = 500;
const DIAS_HECHAS_RECIENTES = 7;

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
    barraAvance(item.avance, { ajustado: item.avanceAjustado }),
    estadoVista.mostrarProyecto && h('span', { class: 'texto-tenue' }, `${item.espacioNombre} · ${item.proyectoNombre}`),
    item.etiquetas.length > 0 && h('div', { class: 'chips' }, item.etiquetas.map(etiquetaVisual)),
    nota(item),
    h('div', { class: 'tarjeta-item__pie' },
      item.checklistTotal > 0 && h('span', {}, `${item.checklistHechos}/${item.checklistTotal}`),
      item.estimacionHoras !== null && h('span', {}, horas(item.estimacionHoras)),
      item.hechoEn ? h('span', { class: 'fecha' }, `Terminado ${formatearDiaDeInstante(item.hechoEn)}`)
        : fechaCompromiso(item),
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

function columna(estado, enlaces) {
  const items = estadoVista.items.filter((item) => item.estado === estado);
  const esHecho = estado === 'HECHO';
  return h('section', { class: 'columna', 'aria-label': TEXTO[estado] },
    h('div', { class: 'columna__cabecera' },
      punto(COLOR_ESTADO[estado]),
      h('h2', {}, TEXTO[estado]),
      h('span', { class: 'contador' }, items.length)),
    esHecho && h('p', { class: 'columna__nota' }, `Terminado en los últimos ${DIAS_HECHAS_RECIENTES} días`),
    items.map(tarjeta),
    estado === 'BACKLOG' && h('a', { class: 'boton boton--secundario boton--chico', href: enlaces.nuevoItem },
      '+ Nuevo ítem'),
    esHecho && h('a', { class: 'boton boton--secundario boton--chico', href: enlaces.hechas }, 'Ver todas las hechas'));
}

function pintar() {
  const { espacioId, proyectoId } = estadoVista.filtros;
  const enlaces = {
    nuevoItem: proyectoId ? `item.html?proyectoId=${proyectoId}` : `item.html${consulta({ espacioId })}`,
    hechas: `items.html${consulta({ espacioId, proyectoId, vista: 'hechas' })}`
  };
  reemplazar(estadoVista.contenedor,
    h('div', { class: 'tablero' }, ESTADOS.map((estado) => columna(estado, enlaces))));
}

function inicioHechasRecientes() {
  const fecha = new Date();
  fecha.setDate(fecha.getDate() - (DIAS_HECHAS_RECIENTES - 1));
  return fechaLocal(fecha);
}

async function cargar() {
  const { espacioId, proyectoId, prioridad, tipo, etiquetaId, q } = estadoVista.filtros;
  const comunes = { espacioId, proyectoId, prioridad, tipo, etiquetaId, q, tamano: MAXIMO_ITEMS };
  const [pendientes, hechas] = await Promise.all([
    api(`/items${consulta({ ...comunes, estado: ESTADOS_PENDIENTES, orden: 'PRIORIDAD' })}`),
    api(`/items${consulta({ ...comunes, estado: ['HECHO'], hechoDesde: inicioHechasRecientes(), orden: 'TERMINADO' })}`)
  ]);
  estadoVista.items = [...pendientes.contenido, ...hechas.contenido];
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
