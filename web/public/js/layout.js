/**
 * Estructura común de las pantallas internas: valida la sesión, arma el riel de módulos (Backlog, Notas, Cursos)
 * y, para el backlog, la barra lateral con la navegación, los espacios activos con sus proyectos
 * y las altas rápidas de espacios y proyectos.
 */
import { api, cerrarSesion, irAlLogin } from './api.js';
import { abrirFormulario } from './dialogos.js';
import { avisar, h, icono, mensajeError, punto, reemplazar } from './dom.js';

const MODULOS = [
  {
    clave: 'backlog',
    texto: 'Backlog',
    destino: 'inicio.html',
    trazos: ['M4 4h4v16H4z', 'M10 4h4v10h-4z', 'M16 4h4v7h-4z']
  },
  {
    clave: 'notas',
    texto: 'Notas',
    destino: 'notas.html',
    trazos: ['M14 3H7a2 2 0 0 0-2 2v14a2 2 0 0 0 2 2h10a2 2 0 0 0 2-2V8z', 'M14 3v5h5', 'M9 13h6', 'M9 17h4']
  },
  {
    clave: 'cursos',
    texto: 'Cursos',
    destino: 'cursos.html',
    trazos: ['M2 8l10-5 10 5-10 5z', 'M6 10v5c0 1.7 2.7 3 6 3s6-1.3 6-3v-5']
  }
];

const NAVEGACION = [
  { clave: 'inicio', texto: 'Inicio', destino: 'inicio.html' },
  { clave: 'items', texto: 'Todos los ítems', destino: 'items.html' },
  { clave: 'tablero', texto: 'Tablero', destino: 'tablero.html' },
  { clave: 'espacios', texto: 'Administrar espacios', destino: 'espacios.html' }
];

function riel(usuario, moduloActivo) {
  return h('nav', { class: 'riel', 'aria-label': 'Módulos' },
    h('span', { class: 'riel__marca', 'aria-hidden': 'true' }, '</>'),
    MODULOS.map((modulo) => h('a', {
      href: modulo.destino,
      class: modulo.clave === moduloActivo ? 'riel__modulo riel__modulo--activo' : 'riel__modulo',
      'aria-current': modulo.clave === moduloActivo ? 'page' : null
    }, icono(modulo.trazos), h('span', {}, modulo.texto))),
    h('div', { class: 'riel__usuario' },
      h('span', { class: 'riel__avatar', title: usuario.username }, usuario.username.charAt(0).toUpperCase()),
      h('button', {
        type: 'button',
        class: 'riel__salir',
        onclick: async () => {
          await cerrarSesion().catch(() => undefined);
          irAlLogin();
        }
      }, 'Salir')));
}

async function verificarSesion() {
  try {
    return await api('/usuarios/me');
  } catch {
    irAlLogin();
    return new Promise(() => {});
  }
}

function colocarRiel(usuario, modulo) {
  const app = document.querySelector('.app');
  app.querySelector('.riel')?.remove();
  app.prepend(riel(usuario, modulo));
}

export async function montarModulo(modulo) {
  const usuario = await verificarSesion();
  colocarRiel(usuario, modulo);
  return { usuario };
}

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
  const usuario = await verificarSesion();
  colocarRiel(usuario, 'backlog');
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
      h('button', { type: 'button', class: 'lateral__accion', onclick: crearEspacio }, '+ Agregar espacio')));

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
