/**
 * Administración del catálogo: crear, renombrar, archivar y restaurar espacios y proyectos
 * (incluidos los archivados), y gestionar las etiquetas.
 */
import { api } from './api.js';
import { abrirFormulario, confirmar } from './dialogos.js';
import { avisar, h, mensajeError, punto, reemplazar } from './dom.js';
import { crearProyecto, montarApp } from './layout.js';

let principal;

async function ejecutar(accion, exito) {
  try {
    await accion();
    if (exito) {
      avisar(exito);
    }
    await pintar();
  } catch (error) {
    avisar(mensajeError(error), true);
  }
}

async function editarEspacio(espacio) {
  const datos = await abrirFormulario({
    titulo: 'Editar espacio',
    campos: [
      { nombre: 'nombre', etiqueta: 'Nombre', requerido: true, maximo: 60, valor: espacio.nombre },
      { nombre: 'color', etiqueta: 'Color', tipo: 'color', valor: espacio.color }
    ]
  });
  if (datos) {
    await ejecutar(() => api(`/espacios/${espacio.id}`, {
      metodo: 'PUT', cuerpo: { nombre: datos.nombre, color: datos.color.toUpperCase() }
    }), 'Espacio actualizado');
  }
}

async function editarProyecto(proyecto, espacios) {
  const datos = await abrirFormulario({
    titulo: 'Editar proyecto',
    campos: [
      { nombre: 'nombre', etiqueta: 'Nombre', requerido: true, maximo: 100, valor: proyecto.nombre },
      { nombre: 'descripcion', etiqueta: 'Descripción', tipo: 'textarea', maximo: 500, filas: 3, valor: proyecto.descripcion },
      {
        nombre: 'espacioId',
        etiqueta: 'Espacio',
        tipo: 'select',
        valor: proyecto.espacioId,
        opciones: espacios.filter((e) => !e.archivado).map((e) => ({ valor: e.id, texto: e.nombre }))
      }
    ]
  });
  if (datos) {
    await ejecutar(() => api(`/proyectos/${proyecto.id}`, {
      metodo: 'PUT',
      cuerpo: { nombre: datos.nombre, descripcion: datos.descripcion, espacioId: Number(datos.espacioId) }
    }), 'Proyecto actualizado');
  }
}

async function archivar(tipo, recurso, ruta) {
  const aceptado = await confirmar({
    titulo: `¿Archivar ${tipo} "${recurso.nombre}"?`,
    mensaje: 'Sus ítems dejarán de aparecer en listas, tableros y el inicio. Puedes restaurarlo aquí mismo.',
    textoConfirmar: 'Archivar'
  });
  if (aceptado) {
    await ejecutar(() => api(ruta, { metodo: 'DELETE' }), `${tipo.charAt(0).toUpperCase()}${tipo.slice(1)} archivado`);
  }
}

function botonArchivo(tipo, recurso, base) {
  return recurso.archivado
    ? h('button', {
      type: 'button', class: 'boton boton--secundario boton--chico',
      onclick: () => ejecutar(() => api(`${base}/restaurar`, { metodo: 'POST' }), 'Restaurado')
    }, 'Restaurar')
    : h('button', {
      type: 'button', class: 'boton boton--aviso boton--chico',
      onclick: () => archivar(tipo, recurso, base)
    }, 'Archivar');
}

function filaProyecto(proyecto, espacios) {
  return h('div', { class: 'administracion__proyecto' },
    h('span', {}, proyecto.nombre, proyecto.descripcion && h('span', { class: 'texto-tenue' }, ` · ${proyecto.descripcion}`)),
    proyecto.archivado && h('span', { class: 'archivado-etiqueta' }, 'Archivado'),
    !proyecto.archivado && h('a', { class: 'boton boton--secundario boton--chico', href: `items.html?proyectoId=${proyecto.id}` }, 'Ver ítems'),
    h('button', { type: 'button', class: 'boton boton--secundario boton--chico', onclick: () => editarProyecto(proyecto, espacios) }, 'Editar'),
    botonArchivo('proyecto', proyecto, `/proyectos/${proyecto.id}`));
}

function tarjetaEspacio(espacio, proyectos, espacios) {
  return h('section', { class: 'panel administracion__espacio', 'aria-label': espacio.nombre },
    h('div', { class: 'administracion__cabecera' },
      punto(espacio.color),
      h('h2', {}, espacio.nombre),
      espacio.archivado && h('span', { class: 'archivado-etiqueta' }, 'Archivado'),
      !espacio.archivado && h('button', { type: 'button', class: 'boton boton--secundario boton--chico', onclick: () => crearProyecto(espacio) }, '+ Proyecto'),
      h('button', { type: 'button', class: 'boton boton--secundario boton--chico', onclick: () => editarEspacio(espacio) }, 'Editar'),
      botonArchivo('espacio', espacio, `/espacios/${espacio.id}`)),
    proyectos.length
      ? proyectos.map((proyecto) => filaProyecto(proyecto, espacios))
      : h('p', { class: 'vacio' }, 'Sin proyectos.'));
}

async function crearEtiqueta() {
  const datos = await abrirFormulario({
    titulo: 'Nueva etiqueta',
    campos: [
      { nombre: 'nombre', etiqueta: 'Nombre', requerido: true, maximo: 40 },
      { nombre: 'color', etiqueta: 'Color', tipo: 'color', valor: '#1B4965' }
    ],
    textoConfirmar: 'Crear etiqueta'
  });
  if (datos) {
    await ejecutar(() => api('/etiquetas', {
      metodo: 'POST', cuerpo: { nombre: datos.nombre, color: datos.color.toUpperCase() }
    }), 'Etiqueta creada');
  }
}

async function eliminarEtiqueta(etiqueta) {
  const aceptado = await confirmar({
    titulo: `¿Eliminar la etiqueta "${etiqueta.nombre}"?`,
    mensaje: 'Se quitará de todos los ítems que la usan. Esta acción no se puede deshacer.',
    textoConfirmar: 'Eliminar'
  });
  if (aceptado) {
    await ejecutar(() => api(`/etiquetas/${etiqueta.id}`, { metodo: 'DELETE' }), 'Etiqueta eliminada');
  }
}

async function pintar() {
  const [espacios, etiquetas] = await Promise.all([api('/espacios?incluirArchivados=true'), api('/etiquetas')]);
  const proyectos = await Promise.all(espacios.map((espacio) => api(`/espacios/${espacio.id}/proyectos?incluirArchivados=true`)));
  reemplazar(principal,
    h('header', { class: 'encabezado' },
      h('div', { class: 'encabezado__titulos' },
        h('span', { class: 'encabezado__ruta' }, 'Catálogo'),
        h('h1', {}, 'Administrar espacios')),
      h('div', { class: 'encabezado__acciones' },
        h('button', {
          type: 'button',
          class: 'boton boton--primario',
          onclick: async () => {
            const datos = await abrirFormulario({
              titulo: 'Nuevo espacio',
              campos: [
                { nombre: 'nombre', etiqueta: 'Nombre', requerido: true, maximo: 60 },
                { nombre: 'color', etiqueta: 'Color', tipo: 'color', valor: '#8FA3AF' }
              ],
              textoConfirmar: 'Crear espacio'
            });
            if (datos) {
              await ejecutar(() => api('/espacios', {
                metodo: 'POST', cuerpo: { nombre: datos.nombre, color: datos.color.toUpperCase() }
              }), 'Espacio creado');
            }
          }
        }, '+ Nuevo espacio'))),
    h('div', { class: 'administracion' },
      espacios.map((espacio, indice) => tarjetaEspacio(espacio, proyectos[indice], espacios))),
    h('section', { class: 'panel administracion', 'aria-label': 'Etiquetas' },
      h('div', { class: 'seccion-titulo' },
        h('h2', {}, 'Etiquetas'),
        h('button', { type: 'button', class: 'boton boton--secundario boton--chico', onclick: crearEtiqueta }, '+ Etiqueta')),
      etiquetas.length === 0 && h('p', { class: 'vacio' }, 'Sin etiquetas.'),
      h('div', { class: 'chips' },
        etiquetas.map((etiqueta) => h('span', { class: 'etiqueta' },
          punto(etiqueta.color),
          etiqueta.nombre,
          h('button', {
            type: 'button',
            class: 'boton-icono',
            'aria-label': `Eliminar etiqueta ${etiqueta.nombre}`,
            onclick: () => eliminarEtiqueta(etiqueta)
          }, '×'))))));
}

async function iniciar() {
  principal = document.getElementById('principal');
  await montarApp({ activo: 'espacios' });
  await pintar();
  principal.removeAttribute('aria-busy');
}

iniciar();
