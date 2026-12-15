/**
 * Notas de reuniones (daily, weekly, puntual y 1 a 1): filtro por tipo en el lateral, lista con avance, alta con un
 * clic y editor organizado por proyectos del backlog: cada proyecto agregado es un bloque con Logros, Acuerdos,
 * Pendientes y Bloqueos, con puntos de casilla por línea y sangría de hasta dos niveles. Enter pasa al campo de
 * nuevo punto, Tab y Mayús+Tab sangran, Retroceso en un punto vacío lo borra. Las daily y weekly pueden traer los pendientes de la anterior.
 */
import { api, consulta } from './api.js';
import { abrirFormulario, confirmar } from './dialogos.js';
import { TRAZOS, avisar, fechaLocal, formatearFecha, h, icono, mensajeError, parametrosUrl, reemplazar } from './dom.js';
import { montarModulo } from './layout.js';

const TIPOS = [
  { clave: 'DAILY', texto: 'Daily', plural: 'Daily', clase: 'chip-reunion--daily' },
  { clave: 'WEEKLY', texto: 'Weekly', plural: 'Weekly', clase: 'chip-reunion--weekly' },
  { clave: 'PUNTUAL', texto: 'Reunión puntual', plural: 'Puntuales', clase: 'chip-reunion--puntual' },
  { clave: 'UNO_A_UNO', texto: '1 a 1', plural: '1 a 1', clase: 'chip-reunion--uno' }
];
const ALTAS = [
  { tipo: 'DAILY', texto: '+ Daily de hoy', primario: true },
  { tipo: 'WEEKLY', texto: '+ Weekly', primario: false },
  { tipo: 'PUNTUAL', texto: '+ Puntual', primario: false },
  { tipo: 'UNO_A_UNO', texto: '+ 1 a 1', primario: false }
];
const ESPERA_BUSQUEDA = 300;

const estado = {
  filtro: 'TODAS',
  q: '',
  lista: [],
  reunion: null,
  enfocar: null,
  temporizadorBusqueda: null,
  contenedores: {}
};

function tipoDe(clave) {
  return TIPOS.find((tipo) => tipo.clave === clave);
}

function visibles() {
  return estado.filtro === 'TODAS' ? estado.lista : estado.lista.filter((reunion) => reunion.tipo === estado.filtro);
}

function cuenta(clave) {
  return clave === 'TODAS' ? estado.lista.length : estado.lista.filter((reunion) => reunion.tipo === clave).length;
}

function chipTipo(tipo, texto) {
  return h('span', { class: `chip-reunion ${tipoDe(tipo).clase}` }, texto ?? tipoDe(tipo).texto);
}

function cambiarVistaMovil(vista) {
  const app = document.querySelector('.app');
  app.classList.toggle('notas--ver-nota', vista === 'editor');
}

function actualizarUrl() {
  const parametros = {};
  if (estado.reunion) {
    parametros.id = estado.reunion.id;
  }
  if (estado.q) {
    parametros.q = estado.q;
  }
  history.replaceState(null, '', `reuniones.html${consulta(parametros)}`);
}

async function cargarLista() {
  estado.lista = await api(`/reuniones${consulta({ q: estado.q || undefined })}`);
  pintarLateral();
  pintarLista();
}

function sincronizarResumen(reunion) {
  const resumen = estado.lista.find((fila) => fila.id === reunion.id);
  if (resumen) {
    Object.assign(resumen, {
      titulo: reunion.titulo,
      fecha: reunion.fecha,
      total: reunion.total,
      hechos: reunion.hechos
    });
  }
}

function aplicar(reunion, enfocar = null) {
  estado.reunion = reunion;
  estado.enfocar = enfocar;
  sincronizarResumen(reunion);
  pintarLista();
  pintarEditor();
}

async function abrir(id) {
  try {
    estado.reunion = await api(`/reuniones/${id}`);
    estado.enfocar = null;
    actualizarUrl();
    pintarLista();
    pintarEditor();
    cambiarVistaMovil('editor');
  } catch (error) {
    avisar(mensajeError(error), true);
  }
}

async function crear(tipo) {
  try {
    const reunion = await api('/reuniones', { metodo: 'POST', cuerpo: { tipo, fecha: fechaLocal(new Date()) } });
    estado.filtro = 'TODAS';
    estado.q = '';
    await cargarLista();
    estado.reunion = reunion;
    actualizarUrl();
    pintarLista();
    pintarEditor();
    cambiarVistaMovil('editor');
    if (tipo === 'PUNTUAL' || tipo === 'UNO_A_UNO') {
      document.getElementById('reunion-titulo')?.select();
    }
  } catch (error) {
    avisar(mensajeError(error), true);
  }
}

async function ejecutar(accion, enfocar = null) {
  try {
    aplicar(await accion(), enfocar);
  } catch (error) {
    avisar(mensajeError(error), true);
    pintarEditor();
  }
}

function datoNuevo(proyectoId, seccion) {
  return `${proyectoId ?? 'sin'}|${seccion}`;
}

function claveNuevo(proyectoId, seccion) {
  return `nuevo:${datoNuevo(proyectoId, seccion)}`;
}

function agregarPunto(proyectoId, seccion, texto, nivel) {
  return ejecutar(() => api(`/reuniones/${estado.reunion.id}/puntos`,
    { metodo: 'POST', cuerpo: { proyectoId, seccion, texto, nivel } }), claveNuevo(proyectoId, seccion));
}

function editarPunto(punto, cambios, enfocar = `punto:${punto.id}`) {
  return ejecutar(() => api(`/reuniones/${estado.reunion.id}/puntos/${punto.id}`,
    { metodo: 'PATCH', cuerpo: cambios }), enfocar);
}

function eliminarPunto(punto, enfocar) {
  return ejecutar(() => api(`/reuniones/${estado.reunion.id}/puntos/${punto.id}`, { metodo: 'DELETE' }), enfocar);
}

async function traerPendientes() {
  try {
    const resultado = await api(`/reuniones/${estado.reunion.id}/traer-pendientes`, { metodo: 'POST' });
    aplicar(resultado.reunion);
    avisar(resultado.traidos === 0
      ? `No hay pendientes por traer de «${resultado.origen}».`
      : `Se trajeron ${resultado.traidos} pendientes de «${resultado.origen}».`);
  } catch (error) {
    avisar(mensajeError(error), true);
  }
}

async function opcionesProyecto() {
  const usados = new Set(estado.reunion.bloques.map((bloque) => bloque.proyectoId));
  const espacios = await api('/espacios');
  const grupos = await Promise.all(espacios.filter((espacio) => !espacio.archivado).map(async (espacio) => {
    const proyectos = await api(`/espacios/${espacio.id}/proyectos`);
    return proyectos.filter((proyecto) => !proyecto.archivado && !usados.has(proyecto.id))
      .map((proyecto) => ({ valor: proyecto.id, texto: `${espacio.nombre} · ${proyecto.nombre}` }));
  }));
  return grupos.flat();
}

async function agregarProyecto() {
  try {
    const opciones = await opcionesProyecto();
    if (opciones.length === 0) {
      avisar('Todos tus proyectos ya están en esta reunión, o aún no creas ninguno en el backlog.', true);
      return;
    }
    const datos = await abrirFormulario({
      titulo: 'Agregar proyecto',
      subtitulo: estado.reunion.titulo,
      campos: [{ nombre: 'proyectoId', etiqueta: 'Proyecto del backlog', tipo: 'select', opciones, requerido: true }],
      textoConfirmar: 'Agregar'
    });
    if (datos) {
      await ejecutar(() => api(`/reuniones/${estado.reunion.id}/proyectos`,
        { metodo: 'POST', cuerpo: { proyectoId: Number(datos.proyectoId) } }), null);
    }
  } catch (error) {
    avisar(mensajeError(error), true);
  }
}

async function quitarProyecto(bloque) {
  const acepta = await confirmar({
    titulo: 'Quitar proyecto',
    mensaje: `Se quitará «${bloque.proyecto}» de esta reunión junto con sus ${contarPuntos(bloque)} puntos.`,
    textoConfirmar: 'Quitar'
  });
  if (acepta) {
    await ejecutar(() => api(`/reuniones/${estado.reunion.id}/proyectos/${bloque.proyectoId}`, { metodo: 'DELETE' }));
  }
}

function contarPuntos(bloque) {
  return bloque.secciones.reduce((suma, seccion) => suma + seccion.puntos.length, 0);
}

async function renombrar(titulo, fecha) {
  const nuevoTitulo = titulo.trim();
  if (!nuevoTitulo || !fecha || (nuevoTitulo === estado.reunion.titulo && fecha === estado.reunion.fecha)) {
    pintarEditor();
    return;
  }
  await ejecutar(() => api(`/reuniones/${estado.reunion.id}`, { metodo: 'PUT', cuerpo: { titulo: nuevoTitulo, fecha } }));
  await cargarLista();
}

async function eliminar() {
  const { id, titulo } = estado.reunion;
  const acepta = await confirmar({
    titulo: 'Eliminar reunión',
    mensaje: `Se eliminará «${titulo}» con todos sus puntos. Esta acción no se puede deshacer.`,
    textoConfirmar: 'Eliminar'
  });
  if (!acepta) {
    return;
  }
  try {
    await api(`/reuniones/${id}`, { metodo: 'DELETE' });
    estado.reunion = null;
    actualizarUrl();
    await cargarLista();
    pintarEditor();
    cambiarVistaMovil('lista');
  } catch (error) {
    avisar(mensajeError(error), true);
  }
}

function comoTexto(reunion) {
  const lineas = [reunion.titulo, ''];
  for (const bloque of reunion.bloques) {
    lineas.push(bloque.proyecto.toUpperCase());
    for (const seccion of bloque.secciones.filter((item) => item.puntos.length > 0)) {
      lineas.push(`  ${seccion.nombre}`);
      for (const punto of seccion.puntos) {
        lineas.push(`${'  '.repeat(punto.nivel + 2)}- [${punto.hecho ? 'x' : ' '}] ${punto.texto}${punto.traspasadoTitulo ? ` (pasó a ${punto.traspasadoTitulo})` : ''}`);
      }
    }
    lineas.push('');
  }
  return lineas.join('\n').trimEnd();
}

async function copiarComoTexto() {
  try {
    await navigator.clipboard.writeText(comoTexto(estado.reunion));
    avisar('Reunión copiada como texto.');
  } catch {
    avisar('No se pudo copiar al portapapeles.', true);
  }
}

function enfocarPendiente() {
  const objetivo = estado.enfocar;
  estado.enfocar = null;
  if (!objetivo) {
    return;
  }
  const [clase, valor] = objetivo.split(/:(.*)/s);
  const selector = clase === 'punto'
    ? `[data-punto="${valor}"] input[type="text"]`
    : `[data-nuevo="${CSS.escape(valor)}"] input`;
  estado.contenedores.editor.querySelector(selector)?.focus();
}

function filaPunto(bloque, seccion, indice, punto) {
  const campo = h('input', {
    type: 'text',
    class: 'reunion-punto__texto',
    maxlength: 500,
    value: punto.texto,
    'aria-label': `Punto de ${seccion.nombre}`
  });
  campo.value = punto.texto;
  campo.addEventListener('change', () => {
    const texto = campo.value.trim();
    if (texto && texto !== punto.texto) {
      editarPunto(punto, { texto });
    } else {
      campo.value = punto.texto;
    }
  });
  campo.addEventListener('keydown', (evento) => {
    if (evento.key === 'Enter') {
      evento.preventDefault();
      campo.blur();
      estado.contenedores.editor.querySelector(`[data-nuevo="${CSS.escape(datoNuevo(bloque.proyectoId, seccion.nombre))}"] input`)?.focus();
    } else if (evento.key === 'Tab') {
      const nivel = punto.nivel + (evento.shiftKey ? -1 : 1);
      if (nivel >= 0 && nivel <= 2) {
        evento.preventDefault();
        editarPunto(punto, { nivel });
      }
    } else if (evento.key === 'Backspace' && campo.value === '') {
      evento.preventDefault();
      const anterior = seccion.puntos[indice - 1];
      eliminarPunto(punto, anterior ? `punto:${anterior.id}` : claveNuevo(bloque.proyectoId, seccion.nombre));
    }
  });
  return h('li', { class: 'reunion-punto', 'data-punto': punto.id, style: { 'margin-left': `${punto.nivel * 28}px` } },
    h('label', { class: 'reunion-punto__casilla' },
      h('input', {
        type: 'checkbox',
        checked: punto.hecho,
        'aria-label': `Marcar como hecho: ${punto.texto}`,
        onchange: (evento) => editarPunto(punto, { hecho: evento.target.checked })
      })),
    campo,
    punto.traspasadoId && h('button', {
      type: 'button',
      class: 'reunion-punto__traspaso',
      title: 'Abrir la reunión a la que pasó este pendiente',
      onclick: () => abrir(punto.traspasadoId)
    }, `→ ${punto.traspasadoTitulo}`),
    h('button', {
      type: 'button',
      class: 'reunion-punto__quitar',
      'aria-label': `Quitar el punto: ${punto.texto}`,
      onclick: () => eliminarPunto(punto, null)
    }, '×'));
}

function campoNuevo(bloque, seccion) {
  const campo = h('input', {
    type: 'text',
    class: 'reunion-punto__texto',
    maxlength: 500,
    placeholder: 'Añadir punto…',
    'aria-label': `Nuevo punto en ${seccion.nombre} de ${bloque.proyecto}`
  });
  const guardar = () => {
    const texto = campo.value.trim();
    if (texto) {
      const ultimo = seccion.puntos.at(-1);
      campo.value = '';
      agregarPunto(bloque.proyectoId, seccion.nombre, texto, ultimo ? ultimo.nivel : 0);
    }
  };
  campo.addEventListener('keydown', (evento) => {
    if (evento.key === 'Enter') {
      evento.preventDefault();
      guardar();
    }
  });
  campo.addEventListener('blur', guardar);
  return h('li', {
    class: 'reunion-punto reunion-punto--nuevo',
    'data-nuevo': datoNuevo(bloque.proyectoId, seccion.nombre)
  }, h('span', { class: 'reunion-punto__mas', 'aria-hidden': 'true' }, '+'), campo);
}

function tarjetaSeccion(bloque, seccion) {
  const hechos = seccion.puntos.filter((punto) => punto.hecho).length;
  return h('section', { class: 'reunion-seccion' },
    h('h4', { class: 'reunion-seccion__titulo' },
      h('span', {}, seccion.nombre),
      seccion.puntos.length > 0 && h('span', { class: 'reunion-seccion__cuenta' }, `${hechos}/${seccion.puntos.length}`)),
    h('ul', { class: 'reunion-seccion__puntos' },
      seccion.puntos.map((punto, indice) => filaPunto(bloque, seccion, indice, punto)),
      campoNuevo(bloque, seccion)));
}

function tarjetaBloque(bloque) {
  return h('article', { class: 'panel reunion-bloque', 'data-proyecto': bloque.proyectoId ?? 'sin' },
    h('header', { class: 'reunion-bloque__cabecera' },
      h('div', { class: 'reunion-bloque__titulos' },
        bloque.espacio && h('span', { class: 'encabezado__ruta' }, bloque.espacio),
        h('h3', {}, bloque.proyecto)),
      bloque.proyectoId !== null && h('button', {
        type: 'button',
        class: 'boton boton--secundario boton--chico',
        'aria-label': `Quitar el proyecto ${bloque.proyecto}`,
        onclick: () => quitarProyecto(bloque)
      }, 'Quitar')),
    bloque.secciones.map((seccion) => tarjetaSeccion(bloque, seccion)));
}

function pintarEditor() {
  const { reunion } = estado;
  if (!reunion) {
    reemplazar(estado.contenedores.editor,
      h('div', { class: 'notas-editor__vacio' },
        h('p', {}, 'Elige una reunión de la lista o crea la de hoy.'),
        h('button', { type: 'button', class: 'boton boton--primario', onclick: () => crear('DAILY') }, '+ Daily de hoy')));
    return;
  }
  const titulo = h('input', {
    id: 'reunion-titulo',
    type: 'text',
    class: 'nota-titulo',
    maxlength: 200,
    'aria-label': 'Título de la reunión'
  });
  titulo.value = reunion.titulo;
  const fecha = h('input', { type: 'date', class: 'reunion-fecha', 'aria-label': 'Fecha de la reunión' });
  fecha.value = reunion.fecha;
  const guardarCabecera = () => renombrar(titulo.value, fecha.value);
  titulo.addEventListener('change', guardarCabecera);
  titulo.addEventListener('keydown', (evento) => {
    if (evento.key === 'Enter') {
      evento.preventDefault();
      titulo.blur();
    }
  });
  fecha.addEventListener('change', guardarCabecera);
  const avance = reunion.total === 0 ? 0 : Math.round(reunion.hechos * 100 / reunion.total);
  const relleno = h('span', { class: 'progreso__barra' });
  relleno.style.setProperty('width', `${avance}%`);
  reemplazar(estado.contenedores.editor,
    h('div', { class: 'notas-editor__barra' },
      h('button', { type: 'button', class: 'boton boton--secundario boton--chico solo-movil', onclick: () => cambiarVistaMovil('lista') }, '‹ Lista'),
      h('span', { class: 'notas-editor__migas' }, `Notas / Reuniones / ${reunion.nombreTipo}`),
      (reunion.tipo === 'DAILY' || reunion.tipo === 'WEEKLY') && h('button', {
        type: 'button',
        class: 'boton boton--secundario boton--chico',
        onclick: traerPendientes
      }, 'Traer pendientes'),
      h('button', { type: 'button', class: 'boton boton--secundario boton--chico', onclick: copiarComoTexto }, 'Copiar como texto'),
      h('button', { type: 'button', class: 'boton boton--aviso boton--chico', onclick: eliminar }, 'Eliminar')),
    h('div', { class: 'notas-editor__cuerpo' },
      titulo,
      h('div', { class: 'reunion-meta' },
        chipTipo(reunion.tipo, reunion.nombreTipo),
        fecha,
        h('span', { class: 'texto-tenue' }, formatearFecha(reunion.fecha))),
      h('div', { class: 'reunion-avance' },
        h('div', {
          class: 'progreso',
          role: 'progressbar',
          'aria-label': 'Avance de los puntos',
          'aria-valuemin': '0',
          'aria-valuemax': '100',
          'aria-valuenow': String(avance)
        }, relleno),
        h('span', { class: 'reunion-avance__texto' }, `${reunion.hechos} de ${reunion.total} · ${avance}%`)),
      reunion.bloques.length === 0 && h('p', { class: 'vacio' },
        'Agrega los proyectos que se tocaron en esta reunión y captura sus logros, acuerdos y pendientes.'),
      reunion.bloques.map(tarjetaBloque),
      h('button', { type: 'button', class: 'boton boton--secundario reunion-agregar', onclick: agregarProyecto }, '+ Agregar proyecto')));
  enfocarPendiente();
}

function filtroLateral({ clave, texto }) {
  const activo = estado.filtro === clave;
  return h('button', {
    type: 'button',
    class: activo ? 'lateral__enlace lateral__enlace--activo arbol__especial' : 'lateral__enlace arbol__especial',
    'aria-current': activo ? 'true' : null,
    onclick: () => {
      estado.filtro = clave;
      pintarLateral();
      pintarLista();
    }
  }, h('span', { class: 'lateral__nombre' }, texto), h('span', { class: 'lateral__contador' }, String(cuenta(clave))));
}

function pintarLateral() {
  reemplazar(estado.contenedores.lateral,
    h('div', { class: 'marca' },
      h('span', { class: 'marca__mark' },
        h('span', { class: 'marca__bracket' }, '<'), 'YiSoft', h('span', { class: 'marca__bracket' }, '/>')),
      h('span', { class: 'marca__etiqueta' }, 'Reuniones')),
    h('nav', { class: 'lateral__nav', 'aria-label': 'Volver' },
      h('a', { href: 'notas.html', class: 'lateral__enlace arbol__especial' },
        icono(TRAZOS.nota, 16), h('span', { class: 'lateral__nombre' }, 'Todas las notas'))),
    h('nav', { class: 'lateral__nav', 'aria-label': 'Tipos de reunión' },
      h('span', { class: 'lateral__seccion' }, 'Reuniones'),
      filtroLateral({ clave: 'TODAS', texto: 'Todas' }),
      TIPOS.map((tipo) => filtroLateral({ clave: tipo.clave, texto: tipo.plural }))));
}

function pintarLista() {
  const filas = visibles();
  const busqueda = h('input', {
    type: 'search',
    maxlength: 100,
    placeholder: 'Buscar en reuniones…',
    'aria-label': 'Buscar en reuniones'
  });
  busqueda.value = estado.q;
  busqueda.addEventListener('input', () => {
    clearTimeout(estado.temporizadorBusqueda);
    estado.temporizadorBusqueda = setTimeout(async () => {
      estado.q = busqueda.value.trim();
      await cargarLista();
      actualizarUrl();
      const campo = estado.contenedores.lista.querySelector('input[type="search"]');
      campo.focus();
      campo.setSelectionRange(campo.value.length, campo.value.length);
    }, ESPERA_BUSQUEDA);
  });
  const selector = h('select', {
    class: 'solo-movil reunion-filtro-movil',
    'aria-label': 'Filtrar por tipo',
    onchange: (evento) => {
      estado.filtro = evento.target.value;
      pintarLateral();
      pintarLista();
    }
  }, [{ clave: 'TODAS', plural: 'Todas' }, ...TIPOS].map((tipo) => h('option', { value: tipo.clave }, tipo.plural)));
  selector.value = estado.filtro;
  reemplazar(estado.contenedores.lista,
    h('div', { class: 'notas-lista__cabecera' },
      h('div', { class: 'notas-lista__titulos' },
        h('span', { class: 'encabezado__ruta' }, 'Notas'),
        h('h1', {}, 'Notas de reuniones')),
      h('div', { class: 'reunion-altas' }, ALTAS.map((alta) => h('button', {
        type: 'button',
        class: alta.primario ? 'boton boton--primario boton--chico' : 'boton boton--secundario boton--chico',
        onclick: () => crear(alta.tipo)
      }, alta.texto))),
      selector,
      h('label', { class: 'buscador' }, icono(TRAZOS.buscar, 16), busqueda)),
    filas.length === 0
      ? h('p', { class: 'vacio notas-lista__vacio' }, estado.q ? 'Ninguna reunión coincide.' : 'Aún no hay reuniones de este tipo.')
      : h('ul', { class: 'notas-lista__items' }, filas.map((reunion) => h('li', {},
        h('button', {
          type: 'button',
          class: estado.reunion?.id === reunion.id ? 'nota-fila nota-fila--activa' : 'nota-fila',
          'aria-current': estado.reunion?.id === reunion.id ? 'true' : null,
          onclick: () => abrir(reunion.id)
        },
        h('span', { class: 'nota-fila__cabecera' },
          h('span', { class: 'nota-fila__titulo' }, reunion.titulo),
          h('span', { class: 'nota-fila__fecha' }, formatearFecha(reunion.fecha))),
        h('span', { class: 'nota-fila__etiquetas' },
          chipTipo(reunion.tipo, reunion.nombreTipo),
          h('span', { class: 'texto-tenue' }, `${reunion.hechos} de ${reunion.total} puntos`)))))));
}

async function iniciar() {
  await montarModulo('notas');
  estado.contenedores = {
    lateral: document.getElementById('lateral'),
    lista: document.getElementById('lista-reuniones'),
    editor: document.getElementById('principal')
  };
  const parametros = parametrosUrl();
  estado.q = parametros.get('q') ?? '';
  await cargarLista();
  const id = Number(parametros.get('id')) || null;
  if (id) {
    await abrir(id);
    if (!estado.reunion) {
      pintarEditor();
    }
  } else {
    pintarEditor();
  }
  estado.contenedores.editor.removeAttribute('aria-busy');
}

iniciar();
