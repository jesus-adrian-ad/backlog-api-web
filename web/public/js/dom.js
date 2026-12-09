/**
 * Utilidades de presentación: construcción segura de elementos (sin innerHTML), textos de los enums,
 * formato de fechas, íconos, barras de avance, avisos y la regla de justificación de cambios de estado.
 */
export const ESTADOS = ['BACKLOG', 'EN_PROGRESO', 'BLOQUEADO', 'HECHO'];
export const ESTADOS_PENDIENTES = ['BACKLOG', 'EN_PROGRESO', 'BLOQUEADO'];
export const PRIORIDADES = ['ALTA', 'MEDIA', 'BAJA'];
export const TIPOS = ['FEATURE', 'BUG', 'TAREA', 'DEUDA_TECNICA'];

export const TEXTO = {
  BACKLOG: 'Backlog',
  EN_PROGRESO: 'En progreso',
  BLOQUEADO: 'Bloqueado',
  HECHO: 'Hecho',
  ALTA: 'Alta',
  MEDIA: 'Media',
  BAJA: 'Baja',
  FEATURE: 'Feature',
  BUG: 'Bug',
  TAREA: 'Tarea',
  DEUDA_TECNICA: 'Deuda técnica',
  COMENTARIO: 'Comentario',
  STOPPER: 'Stopper'
};

const AVANCE = { BACKLOG: 0, EN_PROGRESO: 1, BLOQUEADO: 1, HECHO: 2 };

const MESES = ['ene', 'feb', 'mar', 'abr', 'may', 'jun', 'jul', 'ago', 'sep', 'oct', 'nov', 'dic'];

export function requiereJustificacion(origen, destino) {
  return destino === 'BLOQUEADO' || AVANCE[destino] < AVANCE[origen];
}

export function h(etiqueta, atributos = {}, ...hijos) {
  const elemento = document.createElement(etiqueta);
  for (const [clave, valor] of Object.entries(atributos ?? {})) {
    asignar(elemento, clave, valor);
  }
  agregar(elemento, hijos);
  return elemento;
}

export function reemplazar(contenedor, ...hijos) {
  contenedor.replaceChildren();
  agregar(contenedor, hijos);
}

function asignar(elemento, clave, valor) {
  if (valor === undefined || valor === null || valor === false) {
    return;
  }
  if (clave === 'class') {
    elemento.className = valor;
  } else if (clave === 'style') {
    for (const [propiedad, dato] of Object.entries(valor)) {
      elemento.style.setProperty(propiedad, dato);
    }
  } else if (clave.startsWith('on') && typeof valor === 'function') {
    elemento.addEventListener(clave.slice(2).toLowerCase(), valor);
  } else if (clave in elemento && typeof valor !== 'string') {
    elemento[clave] = valor;
  } else {
    elemento.setAttribute(clave, valor === true ? '' : valor);
  }
}

function agregar(elemento, hijos) {
  for (const hijo of hijos.flat(Infinity)) {
    if (hijo === undefined || hijo === null || hijo === false) {
      continue;
    }
    elemento.append(hijo instanceof Node ? hijo : String(hijo));
  }
}

export function punto(color) {
  return h('span', { class: 'punto', style: { background: color }, 'aria-hidden': 'true' });
}

export function pildoraEstado(estado) {
  return h('span', { class: `pildora pildora-estado estado-${estado}` }, TEXTO[estado]);
}

export function pildoraPrioridad(prioridad) {
  return h('span', { class: `pildora prioridad-${prioridad}` }, TEXTO[prioridad]);
}

export function etiquetaVisual(etiqueta) {
  return h('span', { class: 'etiqueta' }, punto(etiqueta.color), etiqueta.nombre);
}

export function aFecha(iso) {
  const [anio, mes, dia] = iso.split('-').map(Number);
  return new Date(anio, mes - 1, dia);
}

export function formatearFecha(iso) {
  if (!iso) {
    return '—';
  }
  const fecha = aFecha(iso);
  const base = `${String(fecha.getDate()).padStart(2, '0')} ${MESES[fecha.getMonth()]}`;
  return fecha.getFullYear() === new Date().getFullYear() ? base : `${base} ${fecha.getFullYear()}`;
}

export function formatearInstante(instante) {
  const fecha = new Date(instante);
  const hora = fecha.toLocaleTimeString('es-MX', { hour: '2-digit', minute: '2-digit' });
  return `${String(fecha.getDate()).padStart(2, '0')} ${MESES[fecha.getMonth()]} ${fecha.getFullYear()}, ${hora}`;
}

export function icono(trazos, tamano = 20) {
  const espacio = 'http://www.w3.org/2000/svg';
  const svg = document.createElementNS(espacio, 'svg');
  for (const [nombre, valor] of Object.entries({
    width: tamano, height: tamano, viewBox: '0 0 24 24', fill: 'none', stroke: 'currentColor',
    'stroke-width': '2', 'stroke-linecap': 'round', 'stroke-linejoin': 'round', 'aria-hidden': 'true'
  })) {
    svg.setAttribute(nombre, valor);
  }
  for (const trazo of trazos) {
    const path = document.createElementNS(espacio, 'path');
    path.setAttribute('d', trazo);
    svg.append(path);
  }
  return svg;
}

export const TRAZOS = {
  lapiz: ['M4 20h4L19 9l-4-4L4 16z'],
  fijar: ['M12 17v5', 'M9 3h6l-1 6 4 4H6l4-4z'],
  carpeta: ['M3 7a2 2 0 0 1 2-2h4l2 2h8a2 2 0 0 1 2 2v8a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2z'],
  flecha: ['m9 6 6 6-6 6'],
  nota: ['M14 3H7a2 2 0 0 0-2 2v14a2 2 0 0 0 2 2h10a2 2 0 0 0 2-2V8z', 'M14 3v5h5'],
  descargar: ['M12 3v12', 'm7 10 5 5 5-5', 'M4 15v4a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2v-4'],
  subir: ['M12 15V3', 'm7 8 5-5 5 5', 'M4 15v4a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2v-4'],
  vinculo: ['M10 14a5 5 0 0 0 7 0l3-3a5 5 0 0 0-7-7l-1 1', 'M14 10a5 5 0 0 0-7 0l-3 3a5 5 0 0 0 7 7l1-1'],
  buscar: ['M11 18a7 7 0 1 0 0-14 7 7 0 0 0 0 14z', 'm20 20-3.5-3.5'],
  nuevaCarpeta: ['M3 7a2 2 0 0 1 2-2h4l2 2h8a2 2 0 0 1 2 2v8a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2z', 'M12 11v5', 'M9.5 13.5h5']
};

export function barraAvance(avance, { ajustado = false, etiqueta = 'Avance', grande = false } = {}) {
  const relleno = h('span', { class: avance === 100 ? 'avance__relleno avance__relleno--completo' : 'avance__relleno' });
  relleno.style.setProperty('width', `${avance}%`);
  return h('span', { class: grande ? 'avance avance--grande' : 'avance' },
    h('span', {
      class: 'avance__barra',
      role: 'progressbar',
      'aria-label': etiqueta,
      'aria-valuemin': '0',
      'aria-valuemax': '100',
      'aria-valuenow': String(avance)
    }, relleno),
    h('span', { class: 'avance__valor' }, `${avance}%`),
    ajustado && h('span', { class: 'avance__manual', title: 'Ajustado a mano' }, icono(TRAZOS.lapiz, 13),
      h('span', { class: 'solo-lectores' }, 'ajustado a mano')));
}

export function fechaLocal(fecha) {
  const mes = String(fecha.getMonth() + 1).padStart(2, '0');
  return `${fecha.getFullYear()}-${mes}-${String(fecha.getDate()).padStart(2, '0')}`;
}

export function formatearDiaDeInstante(instante) {
  return instante ? formatearFecha(fechaLocal(new Date(instante))) : '—';
}

export function fechaCompromiso(item) {
  if (!item.fechaCompromiso) {
    return h('span', { class: 'fecha' }, '—');
  }
  const texto = item.vencido ? `Vencido ${formatearFecha(item.fechaCompromiso)}` : formatearFecha(item.fechaCompromiso);
  return h('span', { class: item.vencido ? 'fecha fecha--vencida' : 'fecha' }, texto);
}

export function horas(valor) {
  return valor === null || valor === undefined ? '—' : `${Number(valor)} h`;
}

export function mensajeError(error) {
  if (error?.problema?.errores) {
    const detalle = Object.entries(error.problema.errores).map(([campo, texto]) => `${campo}: ${texto}`).join(' · ');
    return `${error.message} (${detalle})`;
  }
  return error?.message ?? 'Ocurrió un error inesperado';
}

export function avisar(mensaje, esError = false) {
  const aviso = h('div', { class: esError ? 'aviso aviso--error' : 'aviso', role: esError ? 'alert' : 'status' }, mensaje);
  document.body.append(aviso);
  setTimeout(() => aviso.remove(), esError ? 6000 : 3000);
}

export function parametrosUrl() {
  return new URLSearchParams(window.location.search);
}

export function numeroParametro(nombre) {
  const valor = parametrosUrl().get(nombre);
  return valor && /^\d+$/.test(valor) ? Number(valor) : null;
}
