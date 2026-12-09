/**
 * Pantalla de inicio: totales, espacios con su distribución por estado y avance promedio, avance por proyecto,
 * ítems próximos o vencidos y bloqueados.
 */
import { api } from './api.js';
import { ESTADOS, TEXTO, barraAvance, fechaCompromiso, h, pildoraPrioridad, punto, reemplazar } from './dom.js';
import { montarApp } from './layout.js';

const COLORES_KPI = { abiertos: '#B7C3CA', enProgreso: '#1B4965', bloqueados: '#E08A2E', vencidos: '#9B2323' };
const CAMPOS_ESTADO = { BACKLOG: 'backlog', EN_PROGRESO: 'enProgreso', BLOQUEADO: 'bloqueados', HECHO: 'hechos' };

function kpi(clave, texto, valor) {
  return h('div', { class: 'panel kpi' },
    h('span', { class: 'kpi__etiqueta' }, punto(COLORES_KPI[clave]), texto),
    h('span', { class: 'kpi__valor' }, valor));
}

function tarjetaEspacio(espacio) {
  const abiertos = espacio.backlog + espacio.enProgreso + espacio.bloqueados;
  const total = abiertos + espacio.hechos;
  return h('a', { class: 'panel tarjeta-espacio', href: `items.html?espacioId=${espacio.id}` },
    h('div', { class: 'tarjeta-espacio__cabecera' },
      punto(espacio.color),
      h('h3', {}, espacio.nombre),
      h('span', { class: 'texto-tenue' }, `${espacio.proyectos} ${espacio.proyectos === 1 ? 'proyecto' : 'proyectos'}`)),
    h('div', { class: 'barra-estados', role: 'img', 'aria-label': `${abiertos} abiertos de ${total}` },
      ESTADOS.map((estado) => h('span', {
        class: `estado-${estado} relleno-estado`,
        style: { flex: `${espacio[CAMPOS_ESTADO[estado]]} 0 0` }
      }))),
    h('span', { class: 'texto-tenue' },
      `${abiertos} abiertos · ${espacio.bloqueados} bloqueados · ${espacio.hechos} hechos`),
    total > 0 && h('span', { class: 'tarjeta-espacio__avance' }, `Avance promedio ${espacio.avance}%`));
}

function avancePorProyecto(proyectos) {
  return h('section', { class: 'panel administracion', 'aria-labelledby': 'avance-titulo' },
    h('div', { class: 'seccion-titulo' },
      h('h2', { id: 'avance-titulo' }, 'Avance por proyecto'),
      h('span', { class: 'texto-tenue' }, 'Promedio del % de sus ítems; los hechos cuentan 100%')),
    proyectos.length === 0
      ? h('p', { class: 'vacio' }, 'Aún no hay proyectos con ítems.')
      : h('div', { class: 'avance-proyectos' },
        proyectos.map((proyecto) => h('a', { class: 'avance-proyecto', href: `items.html?proyectoId=${proyecto.id}` },
          h('span', { class: 'avance-proyecto__nombre' },
            punto(proyecto.espacioColor),
            h('span', {},
              h('span', { class: 'avance-proyecto__titulo' }, proyecto.nombre),
              h('span', { class: 'texto-tenue' }, proyecto.espacioNombre))),
          barraAvance(proyecto.avance, { etiqueta: `Avance de ${proyecto.nombre}` }),
          h('span', { class: 'texto-tenue avance-proyecto__conteo' },
            `${proyecto.items} ${proyecto.items === 1 ? 'ítem' : 'ítems'} · ${proyecto.hechos} ${proyecto.hechos === 1 ? 'hecho' : 'hechos'}`)))));
}

function filaItem(item, detalle) {
  return h('a', { class: 'fila-item', href: `item.html?id=${item.id}` },
    punto(item.espacioColor),
    h('span', { class: 'fila-item__cuerpo' },
      h('span', { class: 'fila-item__titulo' }, item.titulo),
      h('span', { class: 'texto-tenue' }, detalle(item))),
    pildoraPrioridad(item.prioridad),
    fechaCompromiso(item));
}

function listaItems(titulo, items, detalle, vacio) {
  return h('section', { class: 'panel' },
    h('h2', {}, titulo),
    h('div', { class: 'lista-items' },
      items.length ? items.map((item) => filaItem(item, detalle)) : h('p', { class: 'vacio' }, vacio)));
}

async function iniciar() {
  const principal = document.getElementById('principal');
  await montarApp({ activo: 'inicio' });
  const datos = await api('/dashboard');
  const hoy = new Date().toLocaleDateString('es-MX', { weekday: 'long', day: 'numeric', month: 'long' });

  reemplazar(principal,
    h('header', { class: 'encabezado' },
      h('div', { class: 'encabezado__titulos' },
        h('h1', {}, 'Inicio'),
        h('span', { class: 'texto-tenue' }, `${hoy.charAt(0).toUpperCase()}${hoy.slice(1)}`)),
      h('div', { class: 'encabezado__acciones' },
        h('a', { class: 'boton boton--primario', href: 'item.html' }, '+ Nuevo ítem'))),
    h('section', { class: 'kpis', 'aria-label': 'Resumen' },
      kpi('abiertos', 'Abiertos', datos.totales.abiertos),
      kpi('enProgreso', TEXTO.EN_PROGRESO, datos.totales.enProgreso),
      kpi('bloqueados', 'Bloqueados', datos.totales.bloqueados),
      kpi('vencidos', 'Vencidos', datos.totales.vencidos)),
    h('section', { class: 'administracion' },
      h('div', { class: 'seccion-titulo' },
        h('h2', {}, 'Espacios'),
        h('span', { class: 'leyenda' },
          ESTADOS.map((estado) => h('span', {},
            h('span', { class: `cuadro estado-${estado} relleno-estado` }), TEXTO[estado])))),
      h('div', { class: 'rejilla-tarjetas' },
        datos.espacios.map(tarjetaEspacio),
        h('a', { class: 'panel tarjeta-espacio', href: 'espacios.html' },
          h('h3', {}, '+ Agregar o administrar espacios'),
          h('span', { class: 'texto-tenue' }, 'Crea, renombra o archiva espacios y proyectos.')))),
    avancePorProyecto(datos.proyectos),
    h('div', { class: 'dos-columnas' },
      listaItems('Vencidos y próximos a vencer', datos.proximos,
        (item) => `${item.espacioNombre} · ${item.proyectoNombre}`,
        'Nada con fecha compromiso pendiente.'),
      listaItems('Bloqueados', datos.bloqueados,
        (item) => `${item.proyectoNombre} · ${item.motivoEstado ?? 'Sin motivo registrado'}`,
        'No hay ítems bloqueados.')));
  principal.removeAttribute('aria-busy');
}

iniciar();
