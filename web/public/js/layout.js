/**
 * Estructura común de las pantallas internas: valida la sesión y arma la barra lateral con la navegación,
 * los espacios activos con sus proyectos y las altas rápidas de espacios y proyectos.
 */
import { api, cerrarSesion, irAlLogin } from './api.js';
import { abrirFormulario } from './dialogos.js';
import { avisar, h, mensajeError, punto, reemplazar } from './dom.js';

const NAVEGACION = [
  { clave: 'inicio', texto: 'Inicio', destino: 'inicio.html' },
  { clave: 'items', texto: 'Todos los ítems', destino: 'items.html' },
  { clave: 'tablero', texto: 'Tablero', destino: 'tablero.html' },
  { clave: 'espacios', texto: 'Administrar espacios', destino: 'espacios.html' }
];

function enlace(texto, destino, activo, ...extra) {
  return h('a', {
    href: destino,
    class: activo ? 'lateral__enlace lateral__enlace--activo' : 'lateral__enlace',
    'aria-current': activo ? 'page' : null
  }, ...extra, texto);
}

async function crearEspacio() {
  const datos = await abrirFormulario({
    titulo: 'Nuevo espacio',
    campos: [
      { nombre: 'nombre', etiqueta: 'Nombre', requerido: true, maximo: 60, placeholder: 'Ej. Personal' },
      { nombre: 'color', etiqueta: 'Color', tipo: 'color', valor: '#8FA3AF' }
    ],
    textoConfirmar: 'Crear espacio'
  });
  if (!datos) {
    return;
  }
  try {
    const espacio = await api('/espacios', { metodo: 'POST', cuerpo: { nombre: datos.nombre, color: datos.color.toUpperCase() } });
    window.location.href = `items.html?espacioId=${espacio.id}`;
  } catch (error) {
    avisar(mensajeError(error), true);
  }
}

export async function crearProyecto(espacio) {
  const datos = await abrirFormulario({
    titulo: 'Nuevo proyecto',
    subtitulo: espacio.nombre,
    campos: [
      { nombre: 'nombre', etiqueta: 'Nombre', requerido: true, maximo: 100 },
      { nombre: 'descripcion', etiqueta: 'Descripción (opcional)', tipo: 'textarea', maximo: 500, filas: 3 }
    ],
    textoConfirmar: 'Crear proyecto'
  });
  if (!datos) {
    return;
  }
  try {
    const proyecto = await api(`/espacios/${espacio.id}/proyectos`, { metodo: 'POST', cuerpo: datos });
    window.location.href = `items.html?proyectoId=${proyecto.id}`;
  } catch (error) {
    avisar(mensajeError(error), true);
  }
}

function bloqueEspacio(espacio, proyectos, contexto) {
  const vista = contexto.activo === 'tablero' ? 'tablero.html' : 'items.html';
  const espacioActivo = contexto.espacioId === espacio.id && !contexto.proyectoId;
  return h('div', { class: 'lateral__espacio' },
    enlace('', `${vista}?espacioId=${espacio.id}`, espacioActivo,
      punto(espacio.color), h('span', { class: 'lateral__nombre' }, espacio.nombre)),
    h('div', { class: 'lateral__proyectos' },
      proyectos.map((proyecto) => enlace(proyecto.nombre, `${vista}?proyectoId=${proyecto.id}`,
        contexto.proyectoId === proyecto.id)),
      h('button', {
        type: 'button',
        class: 'lateral__accion lateral__accion--chica',
        onclick: () => crearProyecto(espacio)
      }, '+ Proyecto')));
}

export async function montarApp(contexto = {}) {
  const lateral = document.getElementById('lateral');
  let usuario;
  try {
    usuario = await api('/usuarios/me');
  } catch {
    irAlLogin();
    return new Promise(() => {});
  }
  const espacios = await api('/espacios');
  const proyectos = await Promise.all(espacios.map((espacio) => api(`/espacios/${espacio.id}/proyectos`)));
  const proyectosPorEspacio = new Map(espacios.map((espacio, indice) => [espacio.id, proyectos[indice]]));

  reemplazar(lateral,
    h('div', { class: 'marca' },
      h('span', { class: 'marca__mark' },
        h('span', { class: 'marca__bracket' }, '<'), 'YiSoft', h('span', { class: 'marca__bracket' }, '/>')),
      h('span', { class: 'marca__etiqueta' }, 'Backlog')),
    h('nav', { class: 'lateral__nav', 'aria-label': 'Principal' },
      NAVEGACION.map((opcion) => enlace(opcion.texto, opcion.destino,
        contexto.activo === opcion.clave && !contexto.espacioId && !contexto.proyectoId))),
    h('nav', { class: 'lateral__nav', 'aria-label': 'Espacios' },
      h('span', { class: 'lateral__seccion' }, 'Espacios'),
      espacios.map((espacio) => bloqueEspacio(espacio, proyectosPorEspacio.get(espacio.id), contexto)),
      h('button', { type: 'button', class: 'lateral__accion', onclick: crearEspacio }, '+ Agregar espacio')),
    h('div', { class: 'lateral__usuario' },
      h('span', { class: 'lateral__avatar', 'aria-hidden': 'true' }, usuario.username.charAt(0)),
      h('span', { class: 'lateral__nombre' }, usuario.username),
      h('button', {
        type: 'button',
        class: 'lateral__salir',
        onclick: async () => {
          await cerrarSesion().catch(() => undefined);
          irAlLogin();
        }
      }, 'Salir')));

  return { usuario, espacios, proyectosPorEspacio };
}

export function buscarProyecto(proyectosPorEspacio, proyectoId) {
  for (const proyectos of proyectosPorEspacio.values()) {
    const encontrado = proyectos.find((proyecto) => proyecto.id === proyectoId);
    if (encontrado) {
      return encontrado;
    }
  }
  return null;
}
