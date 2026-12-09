/**
 * Renderizador de Markdown a nodos del DOM, sin innerHTML: encabezados, párrafos, listas (con tareas y líneas
 * de continuación con sangría), citas, bloques de código, separadores, tablas simples y formato en línea
 * (negritas, cursivas, tachado, código y enlaces http, https o mailto). Los encabezados bajan un nivel porque
 * el título de la nota es el h1.
 */
import { h } from './dom.js';

const ESQUEMAS_PERMITIDOS = ['http:', 'https:', 'mailto:'];
const EN_LINEA = /(`[^`]+`)|(\*\*[^*]+\*\*|__[^_]+__)|(~~[^~]+~~)|(\*[^*\s][^*]*\*|_[^_\s][^_]*_)|(!?\[[^\]]*\]\([^)\s]+\))/;
const LISTA = /^(\s*)([-*+]|\d+[.)])\s+(.*)$/;
const TAREA = /^\[([ xX])\]\s+(.*)$/;
const CONTINUACION = /^\s{2,}\S/;
const SEPARADOR_TABLA = /^\s*\|?\s*:?-{3,}:?\s*(\|\s*:?-{3,}:?\s*)*\|?\s*$/;

function enlaceSeguro(destino) {
  try {
    const url = new URL(destino, window.location.origin);
    return ESQUEMAS_PERMITIDOS.includes(url.protocol) ? url.href : null;
  } catch {
    return null;
  }
}

export function enLinea(texto) {
  const nodos = [];
  let resto = texto;
  while (resto.length > 0) {
    const coincidencia = EN_LINEA.exec(resto);
    if (!coincidencia) {
      nodos.push(resto);
      break;
    }
    if (coincidencia.index > 0) {
      nodos.push(resto.slice(0, coincidencia.index));
    }
    const [completo, codigo, negrita, tachado, cursiva, enlace] = coincidencia;
    if (codigo) {
      nodos.push(h('code', {}, codigo.slice(1, -1)));
    } else if (negrita) {
      nodos.push(h('strong', {}, enLinea(negrita.slice(2, -2))));
    } else if (tachado) {
      nodos.push(h('del', {}, enLinea(tachado.slice(2, -2))));
    } else if (cursiva) {
      nodos.push(h('em', {}, enLinea(cursiva.slice(1, -1))));
    } else if (enlace) {
      const [, etiqueta, destino] = /^!?\[([^\]]*)\]\(([^)\s]+)\)$/.exec(enlace);
      const href = enlaceSeguro(destino);
      nodos.push(href
        ? h('a', { href, target: '_blank', rel: 'noopener noreferrer' }, etiqueta || destino)
        : etiqueta || destino);
    }
    resto = resto.slice(coincidencia.index + completo.length);
  }
  return nodos;
}

function celdas(linea) {
  return linea.trim().replace(/^\|/, '').replace(/\|$/, '').split('|').map((celda) => celda.trim());
}

function tabla(lineas) {
  const [cabecera, , ...filas] = lineas;
  return h('div', { class: 'md-tabla' },
    h('table', {},
      h('thead', {}, h('tr', {}, celdas(cabecera).map((celda) => h('th', { scope: 'col' }, enLinea(celda))))),
      h('tbody', {}, filas.map((fila) => h('tr', {}, celdas(fila).map((celda) => h('td', {}, enLinea(celda))))))));
}

function elementoLista(contenido) {
  const tarea = TAREA.exec(contenido);
  if (!tarea) {
    return h('li', {}, enLinea(contenido));
  }
  const casilla = h('input', { type: 'checkbox', disabled: true, 'aria-label': tarea[2] });
  casilla.checked = tarea[1].toLowerCase() === 'x';
  return h('li', { class: casilla.checked ? 'md-tarea md-tarea--hecha' : 'md-tarea' }, casilla, h('span', {}, enLinea(tarea[2])));
}

export function renderizar(markdown) {
  const lineas = markdown.replace(/\r\n?/g, '\n').split('\n');
  const bloques = [];
  let indice = 0;
  while (indice < lineas.length) {
    const linea = lineas[indice];
    const limpia = linea.trim();
    if (limpia.startsWith('```')) {
      const codigo = [];
      indice += 1;
      while (indice < lineas.length && !lineas[indice].trim().startsWith('```')) {
        codigo.push(lineas[indice]);
        indice += 1;
      }
      bloques.push(h('pre', { class: 'md-codigo' }, h('code', {}, codigo.join('\n'))));
      indice += 1;
      continue;
    }
    if (!limpia) {
      indice += 1;
      continue;
    }
    const encabezado = /^(#{1,6})\s+(.*)$/.exec(limpia);
    if (encabezado) {
      const nivel = Math.min(encabezado[1].length + 1, 6);
      bloques.push(h(`h${nivel}`, { class: 'md-encabezado' }, enLinea(encabezado[2])));
      indice += 1;
      continue;
    }
    if (/^(-{3,}|\*{3,}|_{3,})$/.test(limpia)) {
      bloques.push(h('hr', {}));
      indice += 1;
      continue;
    }
    if (limpia.includes('|') && SEPARADOR_TABLA.test(lineas[indice + 1] ?? '')) {
      const filas = [];
      while (indice < lineas.length && lineas[indice].includes('|')) {
        filas.push(lineas[indice]);
        indice += 1;
      }
      bloques.push(tabla(filas));
      continue;
    }
    if (limpia.startsWith('>')) {
      const cita = [];
      while (indice < lineas.length && lineas[indice].trim().startsWith('>')) {
        cita.push(lineas[indice].trim().replace(/^>\s?/, ''));
        indice += 1;
      }
      bloques.push(h('blockquote', { class: 'md-cita' }, renderizar(cita.join('\n'))));
      continue;
    }
    const lista = LISTA.exec(linea);
    if (lista) {
      const ordenada = /^\d/.test(lista[2]);
      const elementos = [];
      while (indice < lineas.length) {
        const actual = LISTA.exec(lineas[indice]);
        if (!actual || /^\d/.test(actual[2]) !== ordenada) {
          break;
        }
        const texto = [actual[3]];
        indice += 1;
        while (indice < lineas.length && CONTINUACION.test(lineas[indice]) && !LISTA.exec(lineas[indice])) {
          texto.push(lineas[indice].trim());
          indice += 1;
        }
        elementos.push(elementoLista(texto.join(' ')));
      }
      bloques.push(h(ordenada ? 'ol' : 'ul', { class: 'md-lista' }, elementos));
      continue;
    }
    const parrafo = [];
    while (indice < lineas.length && lineas[indice].trim() && !/^(#{1,6}\s|```|>|(-{3,}|\*{3,})$)/.test(lineas[indice].trim())
      && !LISTA.exec(lineas[indice])) {
      parrafo.push(lineas[indice].trim());
      indice += 1;
    }
    bloques.push(h('p', {}, enLinea(parrafo.join(' '))));
  }
  const fragmento = document.createDocumentFragment();
  fragmento.append(...bloques);
  return fragmento;
}
