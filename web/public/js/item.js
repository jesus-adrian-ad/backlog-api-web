/**
 * Detalle de un ítem: alta y edición de sus datos, cambio de estado con justificación obligatoria al regresar
 * o bloquear, avance (automático por checklist o ajustado a mano, con sugerencias de cambio de estado),
 * checklist, notas vinculadas y bitácora de comentarios y stoppers. Sin id en la URL funciona como "Nuevo ítem".
 */
import { api } from './api.js';
import { abrirFormulario, confirmar } from './dialogos.js';
import {
  ESTADOS, PRIORIDADES, TEXTO, TIPOS, TRAZOS, avisar, barraAvance, formatearInstante, h, icono, mensajeError,
  numeroParametro, reemplazar, requiereJustificacion
} from './dom.js';
import { montarApp } from './layout.js';

const ID_FORMULARIO = 'formulario-item';

const vista = {
  item: null,
  etiquetas: [],
  app: null,
  estadoPendiente: null,
  sugerenciaDescartada: null,
  secciones: {}
};

function opcion(valor, texto) {
  return h('option', { value: valor }, texto);
}

function selectorProyecto(proyectoSeleccionado) {
  const grupos = vista.app.espacios.map((espacio) => h('optgroup', { label: espacio.nombre },
    vista.app.proyectosPorEspacio.get(espacio.id).map((proyecto) => opcion(proyecto.id, proyecto.nombre))));
  const control = h('select', { name: 'proyectoId', form: ID_FORMULARIO, required: true }, grupos);
  const existe = [...control.options].some((item) => Number(item.value) === proyectoSeleccionado);
  if (proyectoSeleccionado && !existe && vista.item) {
    control.append(opcion(proyectoSeleccionado, `${vista.item.proyectoNombre} (archivado)`));
  }
  if (proyectoSeleccionado) {
    control.value = String(proyectoSeleccionado);
  }
  return h('label', { class: 'campo' }, 'Proyecto', control);
}

function selectorEnum(nombre, etiqueta, valores, valor) {
  const control = h('select', { name: nombre, form: ID_FORMULARIO }, valores.map((clave) => opcion(clave, TEXTO[clave])));
  control.value = valor;
  return h('label', { class: 'campo' }, etiqueta, control);
}

function campoEntrada(nombre, etiqueta, atributos, valor) {
  const control = h('input', { name: nombre, form: ID_FORMULARIO, ...atributos });
  control.value = valor ?? '';
  return h('label', { class: 'campo' }, etiqueta, control);
}

function seleccionEtiquetas(seleccionadas) {
  const contenedor = h('div', { class: 'etiquetas-seleccion' });
  const pintarEtiquetas = (marcadas) => reemplazar(contenedor,
    vista.etiquetas.map((etiqueta) => {
      const casilla = h('input', { type: 'checkbox', name: 'etiquetaIds', value: etiqueta.id, form: ID_FORMULARIO });
      casilla.checked = marcadas.has(etiqueta.id);
      return h('label', {}, casilla, etiqueta.nombre);
    }),
    h('button', {
      type: 'button',
      class: 'boton boton--secundario boton--chico',
      onclick: async () => {
        const datos = await abrirFormulario({
          titulo: 'Nueva etiqueta',
          campos: [
            { nombre: 'nombre', etiqueta: 'Nombre', requerido: true, maximo: 40 },
            { nombre: 'color', etiqueta: 'Color', tipo: 'color', valor: '#1B4965' }
          ],
          textoConfirmar: 'Crear etiqueta'
        });
        if (!datos) {
          return;
        }
        try {
          const nueva = await api('/etiquetas', { metodo: 'POST', cuerpo: { nombre: datos.nombre, color: datos.color.toUpperCase() } });
          const actuales = new Set([...contenedor.querySelectorAll('input:checked')].map((c) => Number(c.value)));
          vista.etiquetas = [...vista.etiquetas, nueva].sort((a, b) => a.nombre.localeCompare(b.nombre));
          pintarEtiquetas(new Set([...actuales, nueva.id]));
        } catch (error) {
          avisar(mensajeError(error), true);
        }
      }
    }, '+ Etiqueta'));
  pintarEtiquetas(new Set(seleccionadas));
  return h('fieldset', { class: 'campo' }, h('legend', {}, 'Etiquetas'), contenedor);
}

function leerFormulario(formulario) {
  const datos = new FormData(formulario);
  const estimacion = datos.get('estimacionHoras');
  return {
    proyectoId: Number(datos.get('proyectoId')),
    titulo: datos.get('titulo').trim(),
    descripcion: datos.get('descripcion').trim() || null,
    tipo: datos.get('tipo'),
    prioridad: datos.get('prioridad'),
    estimacionHoras: estimacion === '' ? null : Number(estimacion),
    fechaCompromiso: datos.get('fechaCompromiso') || null,
    etiquetaIds: datos.getAll('etiquetaIds').map(Number)
  };
}

async function guardar(evento) {
  evento.preventDefault();
  const cuerpo = leerFormulario(evento.target);
  try {
    if (vista.item) {
      vista.item = await api(`/items/${vista.item.id}`, { metodo: 'PUT', cuerpo });
      avisar('Cambios guardados');
      pintarEstado();
    } else {
      const creado = await api(`/proyectos/${cuerpo.proyectoId}/items`, { metodo: 'POST', cuerpo });
      window.location.replace(`item.html?id=${creado.id}`);
    }
  } catch (error) {
    avisar(mensajeError(error), true);
  }
}

async function alternarArchivo() {
  const item = vista.item;
  if (!item.archivado) {
    const aceptado = await confirmar({
      titulo: '¿Archivar este ítem?',
      mensaje: 'Deja de aparecer en listas y tableros. Puedes verlo con "Mostrar archivados" y restaurarlo.',
      textoConfirmar: 'Archivar'
    });
    if (!aceptado) {
      return;
    }
  }
  try {
    if (item.archivado) {
      vista.item = await api(`/items/${item.id}/restaurar`, { metodo: 'POST' });
      avisar('Ítem restaurado');
    } else {
      await api(`/items/${item.id}`, { metodo: 'DELETE' });
      vista.item = { ...item, archivado: true };
      avisar('Ítem archivado');
    }
    pintarAcciones();
  } catch (error) {
    avisar(mensajeError(error), true);
  }
}

async function aplicarEstado(destino, justificacion) {
  try {
    vista.item = await api(`/items/${vista.item.id}/estado`, {
      metodo: 'PATCH',
      cuerpo: { estado: destino, justificacion }
    });
    vista.estadoPendiente = null;
    avisar(`Estado: ${TEXTO[destino]}`);
    pintarEstado();
    pintarAvance();
    await pintarComentarios();
  } catch (error) {
    avisar(mensajeError(error), true);
  }
}

function pintarEstado() {
  const contenedor = vista.secciones.estado;
  if (!vista.item) {
    reemplazar(contenedor);
    return;
  }
  const pendiente = vista.estadoPendiente;
  const control = h('select', { 'aria-label': 'Estado' }, ESTADOS.map((estado) => opcion(estado, TEXTO[estado])));
  control.value = pendiente ?? vista.item.estado;
  control.addEventListener('change', () => {
    const destino = control.value;
    if (destino === vista.item.estado) {
      vista.estadoPendiente = null;
      pintarEstado();
    } else if (requiereJustificacion(vista.item.estado, destino)) {
      vista.estadoPendiente = destino;
      pintarEstado();
      contenedor.querySelector('textarea')?.focus();
    } else {
      aplicarEstado(destino, null);
    }
  });
  const partes = [h('label', { class: 'campo' }, 'Estado', control)];
  if (pendiente) {
    const texto = h('textarea', { rows: 3, maxlength: 2000, placeholder: 'Justificación obligatoria' });
    const confirmarBoton = h('button', { type: 'submit', class: 'boton boton--primario boton--chico', disabled: true }, 'Confirmar');
    texto.addEventListener('input', () => {
      confirmarBoton.disabled = texto.value.trim().length === 0;
    });
    const cuadro = h('form', { class: 'cuadro-justificacion' },
      h('span', { class: 'cuadro-justificacion__transicion' }, `${TEXTO[vista.item.estado]} → ${TEXTO[pendiente]}`),
      h('label', { class: 'campo campo--claro' },
        pendiente === 'BLOQUEADO' ? '¿Por qué se bloquea?' : '¿Por qué se regresa?', texto),
      h('div', { class: 'acciones-fila' },
        h('button', {
          type: 'button',
          class: 'boton boton--secundario boton--chico',
          onclick: () => {
            vista.estadoPendiente = null;
            pintarEstado();
          }
        }, 'Cancelar'),
        confirmarBoton));
    cuadro.addEventListener('submit', (evento) => {
      evento.preventDefault();
      aplicarEstado(pendiente, texto.value.trim());
    });
    partes.push(cuadro);
  }
  reemplazar(contenedor, partes);
}

async function ajustarAvance(manual) {
  try {
    vista.item = await api(`/items/${vista.item.id}/avance`, { metodo: 'PUT', cuerpo: { manual } });
    pintarAvance();
  } catch (error) {
    avisar(mensajeError(error), true);
  }
}

function redondearAPaso(valor) {
  return Math.round(valor / 5) * 5;
}

function sugerencia(item) {
  if (vista.sugerenciaDescartada === `${item.estado}:${item.avance}`) {
    return null;
  }
  if (item.avance === 100 && item.estado !== 'HECHO') {
    return { clase: 'sugerencia sugerencia--exito', fuerte: 'Llegó al 100%.', texto: ' ¿Lo pasas a Hecho?', destino: 'HECHO', boton: 'Mover a Hecho' };
  }
  if (item.estado === 'BACKLOG' && item.avance > 0) {
    return { clase: 'sugerencia sugerencia--info', fuerte: 'Ya tiene avance', texto: ' y sigue en Backlog. ¿Lo pasas a En progreso?', destino: 'EN_PROGRESO', boton: 'Pasar a En progreso' };
  }
  return null;
}

function explicacionAvance(item) {
  const hechos = item.checklist.filter((punto) => punto.hecho).length;
  if (item.estado === 'HECHO') {
    return 'Está en Hecho, así que cuenta como 100%.';
  }
  if (item.avanceAjustado) {
    return `Ajustado a mano. El checklist marcaría ${item.avanceChecklist}%.`;
  }
  return item.checklist.length
    ? `Calculado del checklist: ${hechos} de ${item.checklist.length} puntos.`
    : 'Sin checklist: agrega puntos o ajústalo a mano.';
}

function pintarAvance() {
  const contenedor = vista.secciones.avance;
  const item = vista.item;
  if (!item) {
    reemplazar(contenedor);
    return;
  }
  const esHecho = item.estado === 'HECHO';
  const segmento = (texto, activo, accion) => h('button', {
    type: 'button',
    role: 'radio',
    'aria-checked': String(activo),
    class: activo ? 'segmento segmento--activo' : 'segmento',
    disabled: esHecho,
    onclick: () => !activo && accion()
  }, texto);
  const partes = [
    h('div', { class: 'seccion-titulo' },
      h('h2', {}, 'Avance'),
      h('div', { class: 'segmentos', role: 'radiogroup', 'aria-label': 'Cómo se calcula el avance' },
        segmento('Automático', !item.avanceAjustado, () => ajustarAvance(null)),
        segmento('Manual', item.avanceAjustado, () => ajustarAvance(redondearAPaso(item.avanceChecklist))))),
    barraAvance(item.avance, { grande: true, etiqueta: 'Avance del ítem' }),
    h('p', { class: 'texto-tenue avance-explicacion' }, explicacionAvance(item))
  ];
  if (item.avanceAjustado && !esHecho) {
    const rango = h('input', { type: 'range', min: '0', max: '100', step: '5', 'aria-describedby': 'avance-rango-valor' });
    rango.value = String(item.avance);
    const salida = h('output', { id: 'avance-rango-valor' }, `${item.avance}%`);
    rango.addEventListener('input', () => {
      salida.textContent = `${rango.value}%`;
    });
    rango.addEventListener('change', () => ajustarAvance(Number(rango.value)));
    partes.push(h('label', { class: 'campo avance-rango' },
      h('span', { class: 'avance-rango__etiqueta' }, 'Ajustar a mano (pasos de 5%)', salida), rango));
  }
  const propuesta = sugerencia(item);
  if (propuesta) {
    partes.push(h('div', { class: propuesta.clase, role: 'status' },
      h('span', {}, h('strong', {}, propuesta.fuerte), propuesta.texto),
      h('div', { class: 'acciones-fila' },
        h('button', {
          type: 'button',
          class: 'boton boton--secundario boton--chico',
          onclick: () => {
            vista.sugerenciaDescartada = `${item.estado}:${item.avance}`;
            pintarAvance();
          }
        }, 'Ahora no'),
        h('button', {
          type: 'button',
          class: propuesta.destino === 'HECHO' ? 'boton boton--primario boton--chico' : 'boton boton--azul boton--chico',
          onclick: () => aplicarEstado(propuesta.destino, null)
        }, propuesta.boton))));
  }
  reemplazar(contenedor, partes);
}

async function crearNotaVinculada() {
  try {
    const nota = await api('/notas', {
      metodo: 'POST',
      cuerpo: { titulo: vista.item.titulo, contenido: `# ${vista.item.titulo}\n\n`, itemId: vista.item.id }
    });
    window.location.href = `notas.html?nota=${nota.id}`;
  } catch (error) {
    avisar(mensajeError(error), true);
  }
}

async function vincularNotaExistente() {
  const pagina = await api('/notas?tamano=500');
  const candidatas = pagina.contenido.filter((nota) => nota.vinculo?.tipo !== 'ITEM' || nota.vinculo.id !== vista.item.id);
  if (candidatas.length === 0) {
    avisar('No hay otras notas para vincular; crea una nueva.');
    return;
  }
  const datos = await abrirFormulario({
    titulo: 'Vincular nota',
    subtitulo: vista.item.titulo,
    descripcion: 'Si la nota ya estaba vinculada a otro proyecto o ítem, se cambia a este.',
    campos: [{ nombre: 'notaId', etiqueta: 'Nota', tipo: 'select', opciones: candidatas.map((nota) => ({ valor: nota.id, texto: nota.titulo })) }],
    textoConfirmar: 'Vincular'
  });
  if (!datos) {
    return;
  }
  try {
    const nota = await api(`/notas/${datos.notaId}`);
    await api(`/notas/${nota.id}`, {
      metodo: 'PUT',
      cuerpo: { titulo: nota.titulo, contenido: nota.contenido, carpetaId: nota.carpetaId, proyectoId: null, itemId: vista.item.id }
    });
    avisar('Nota vinculada');
    await pintarNotas();
  } catch (error) {
    avisar(mensajeError(error), true);
  }
}

async function pintarNotas() {
  const contenedor = vista.secciones.notas;
  if (!vista.item) {
    reemplazar(contenedor);
    return;
  }
  const pagina = await api(`/notas?itemId=${vista.item.id}`);
  reemplazar(contenedor,
    h('span', { class: 'campo' }, 'Notas vinculadas'),
    pagina.contenido.length
      ? h('div', { class: 'notas-vinculadas' }, pagina.contenido.map((nota) => h('a', { class: 'nota-vinculada', href: `notas.html?nota=${nota.id}` },
        icono(TRAZOS.nota, 16), h('span', { class: 'nota-vinculada__titulo' }, nota.titulo))))
      : h('p', { class: 'texto-tenue' }, 'Sin notas todavía.'),
    h('div', { class: 'acciones-fila' },
      h('button', { type: 'button', class: 'boton boton--secundario boton--chico', onclick: vincularNotaExistente }, 'Vincular nota'),
      h('button', { type: 'button', class: 'boton boton--secundario boton--chico', onclick: crearNotaVinculada }, 'Nueva nota')));
}

function pintarAcciones() {
  const item = vista.item;
  const volver = item ? `items.html?proyectoId=${item.proyectoId}` : 'items.html';
  reemplazar(vista.secciones.acciones,
    h('button', { type: 'submit', form: ID_FORMULARIO, class: 'boton boton--primario boton--grande' },
      item ? 'Guardar cambios' : 'Crear ítem'),
    h('div', { class: 'acciones-fila' },
      h('a', { class: 'boton boton--secundario', href: volver }, item ? 'Volver' : 'Cancelar'),
      item && h('button', { type: 'button', class: 'boton boton--aviso', onclick: alternarArchivo },
        item.archivado ? 'Restaurar' : 'Archivar')),
    item && h('div', { class: 'metadatos' },
      h('span', {}, `Creado ${formatearInstante(item.creadoEn)}`),
      item.hechoEn && h('span', {}, `Terminado ${formatearInstante(item.hechoEn)}`),
      h('span', {}, `Actualizado ${formatearInstante(item.actualizadoEn)}`)));
}

async function accionChecklist(peticion) {
  try {
    await peticion();
    vista.item = await api(`/items/${vista.item.id}`);
    pintarChecklist();
    pintarAvance();
  } catch (error) {
    avisar(mensajeError(error), true);
  }
}

function pintarChecklist() {
  const contenedor = vista.secciones.checklist;
  if (!vista.item) {
    reemplazar(contenedor);
    return;
  }
  const puntos = vista.item.checklist;
  const hechos = puntos.filter((p) => p.hecho).length;
  const base = `/items/${vista.item.id}/checklist`;
  const nuevo = h('input', { type: 'text', maxlength: 200, required: true, placeholder: 'Agregar un punto…', 'aria-label': 'Nuevo punto de checklist' });
  const formulario = h('form', { class: 'formulario-linea' },
    h('label', { class: 'campo' }, nuevo),
    h('button', { type: 'submit', class: 'boton boton--secundario' }, 'Agregar'));
  formulario.addEventListener('submit', (evento) => {
    evento.preventDefault();
    accionChecklist(() => api(base, { metodo: 'POST', cuerpo: { texto: nuevo.value.trim() } }));
  });
  const barra = h('div', { class: 'progreso__barra' });
  barra.style.setProperty('width', `${puntos.length ? Math.round((hechos / puntos.length) * 100) : 0}%`);
  reemplazar(contenedor,
    h('div', { class: 'seccion-titulo' },
      h('h2', {}, 'Checklist'),
      h('span', { class: 'texto-tenue' }, `${hechos} de ${puntos.length}`)),
    h('div', { class: 'progreso', role: 'progressbar', 'aria-valuemin': '0', 'aria-valuemax': String(puntos.length), 'aria-valuenow': String(hechos) }, barra),
    h('div', { class: 'checklist' },
      puntos.map((punto) => {
        const casilla = h('input', { type: 'checkbox' });
        casilla.checked = punto.hecho;
        casilla.addEventListener('change', () => accionChecklist(
          () => api(`${base}/${punto.id}`, { metodo: 'PATCH', cuerpo: { hecho: casilla.checked } })));
        return h('div', { class: punto.hecho ? 'checklist__punto checklist__punto--hecho' : 'checklist__punto' },
          h('label', {}, casilla, h('span', {}, punto.texto)),
          h('button', {
            type: 'button',
            class: 'boton-icono',
            'aria-label': `Quitar "${punto.texto}"`,
            onclick: () => accionChecklist(() => api(`${base}/${punto.id}`, { metodo: 'DELETE' }))
          }, '×'));
      })),
    formulario);
}

function insignia(comentario) {
  if (comentario.tipo !== 'CAMBIO_ESTADO') {
    return h('span', { class: `insignia insignia--${comentario.tipo}` }, TEXTO[comentario.tipo]);
  }
  const transicion = `${TEXTO[comentario.estadoAnterior]} → ${TEXTO[comentario.estadoNuevo]}`;
  return comentario.estadoNuevo === 'BLOQUEADO'
    ? h('span', { class: 'insignia insignia--BLOQUEO' }, `Bloqueo · ${transicion}`)
    : h('span', { class: 'insignia insignia--CAMBIO_ESTADO' }, `Estado · ${transicion}`);
}

async function pintarComentarios() {
  const contenedor = vista.secciones.comentarios;
  if (!vista.item) {
    reemplazar(contenedor);
    return;
  }
  const comentarios = await api(`/items/${vista.item.id}/comentarios`);
  const texto = h('textarea', { name: 'texto', rows: 3, maxlength: 2000, required: true, placeholder: 'Avance, duda o stopper…' });
  const stopper = h('input', { type: 'checkbox', name: 'stopper' });
  const formulario = h('form', { class: 'formulario-comentario' },
    h('label', { class: 'campo campo--claro' }, 'Nuevo comentario', texto),
    h('div', { class: 'formulario-comentario__pie' },
      h('label', { class: 'casilla' }, stopper, 'Marcar como stopper'),
      h('button', { type: 'submit', class: 'boton boton--azul' }, 'Comentar')));
  formulario.addEventListener('submit', async (evento) => {
    evento.preventDefault();
    try {
      await api(`/items/${vista.item.id}/comentarios`, {
        metodo: 'POST',
        cuerpo: { texto: texto.value.trim(), stopper: stopper.checked }
      });
      await pintarComentarios();
    } catch (error) {
      avisar(mensajeError(error), true);
    }
  });
  reemplazar(contenedor,
    h('div', { class: 'seccion-titulo' },
      h('h2', {}, 'Comentarios'),
      h('span', { class: 'texto-tenue' }, comentarios.length)),
    formulario,
    h('div', { class: 'bitacora' },
      comentarios.length === 0 && h('p', { class: 'vacio' }, 'Sin comentarios todavía.'),
      comentarios.map((comentario) => h('article', { class: 'bitacora__entrada' },
        h('div', { class: 'bitacora__cabecera' },
          insignia(comentario),
          h('span', { class: 'texto-tenue' }, formatearInstante(comentario.creadoEn))),
        comentario.texto && h('p', { class: 'bitacora__texto' }, comentario.texto)))));
}

function proyectoPorDefecto() {
  const proyectoId = numeroParametro('proyectoId');
  if (proyectoId) {
    return proyectoId;
  }
  const espacioId = numeroParametro('espacioId');
  const candidatos = espacioId
    ? vista.app.proyectosPorEspacio.get(espacioId) ?? []
    : [...vista.app.proyectosPorEspacio.values()].flat();
  return candidatos[0]?.id ?? null;
}

async function iniciar() {
  const principal = document.getElementById('principal');
  const id = numeroParametro('id');
  vista.app = await montarApp({ activo: 'items' });
  const [etiquetas, item] = await Promise.all([api('/etiquetas'), id ? api(`/items/${id}`) : null]);
  vista.etiquetas = etiquetas;
  vista.item = item;
  const proyectoId = item?.proyectoId ?? proyectoPorDefecto();

  if (!proyectoId) {
    reemplazar(principal,
      h('h1', {}, 'Nuevo ítem'),
      h('div', { class: 'panel' },
        h('p', {}, 'Primero crea un proyecto: usa "+ Proyecto" debajo de un espacio en la barra lateral.')));
    principal.removeAttribute('aria-busy');
    return;
  }

  const titulo = h('input', { name: 'titulo', maxlength: 200, required: true, placeholder: 'Título del ítem' });
  titulo.value = item?.titulo ?? '';
  const descripcion = h('textarea', { name: 'descripcion', rows: 6, maxlength: 5000, placeholder: 'Contexto, criterios de aceptación…' });
  descripcion.value = item?.descripcion ?? '';
  const formulario = h('form', { id: ID_FORMULARIO, class: 'administracion' },
    h('label', { class: 'campo campo--titulo' }, 'Título', titulo),
    h('label', { class: 'campo' }, 'Descripción', descripcion));
  formulario.addEventListener('submit', guardar);

  vista.secciones = {
    estado: h('div', {}),
    acciones: h('div', { class: 'administracion' }),
    avance: h('section', { class: 'panel administracion', 'aria-label': 'Avance' }),
    notas: h('div', { class: 'administracion notas-del-item' }),
    checklist: h('section', { class: 'panel administracion', 'aria-label': 'Checklist' }),
    comentarios: h('section', { class: 'panel administracion', 'aria-label': 'Comentarios' })
  };
  if (!item) {
    vista.secciones.checklist.hidden = true;
    vista.secciones.avance.hidden = true;
    vista.secciones.comentarios.hidden = true;
  }

  reemplazar(principal,
    h('header', { class: 'encabezado' },
      h('div', { class: 'encabezado__titulos' },
        h('span', { class: 'encabezado__ruta' },
          item ? `${item.espacioNombre} / ${item.proyectoNombre} / #${item.id}` : 'Nuevo ítem'),
        h('h1', {}, item ? 'Detalle del ítem' : 'Nuevo ítem'))),
    h('div', { class: 'detalle' },
      h('div', { class: 'detalle__cuerpo' }, formulario, vista.secciones.avance, vista.secciones.checklist,
        vista.secciones.comentarios),
      h('aside', { class: 'panel detalle__lateral', 'aria-label': 'Propiedades' },
        selectorProyecto(proyectoId),
        h('div', { class: 'rejilla-2' },
          selectorEnum('tipo', 'Tipo', TIPOS, item?.tipo ?? 'TAREA'),
          selectorEnum('prioridad', 'Prioridad', PRIORIDADES, item?.prioridad ?? 'MEDIA'),
          campoEntrada('estimacionHoras', 'Estimación (h)', { type: 'number', min: '0', max: '9999.99', step: '0.25' }, item?.estimacionHoras),
          campoEntrada('fechaCompromiso', 'Compromiso', { type: 'date' }, item?.fechaCompromiso)),
        vista.secciones.estado,
        seleccionEtiquetas(item?.etiquetas.map((e) => e.id) ?? []),
        vista.secciones.notas,
        vista.secciones.acciones)));

  pintarEstado();
  pintarAcciones();
  pintarChecklist();
  pintarAvance();
  await Promise.all([pintarComentarios(), pintarNotas()]);
  principal.removeAttribute('aria-busy');
  if (!item) {
    titulo.focus();
  }
}

iniciar();
