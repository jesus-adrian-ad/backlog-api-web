/**
 * Utilidades de presentación: construcción segura de elementos (sin innerHTML), textos de los enums,
 * formato de fechas, avisos y la regla de justificación de cambios de estado.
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
