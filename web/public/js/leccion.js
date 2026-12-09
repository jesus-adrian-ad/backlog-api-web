/**
 * Lección de un curso: contenido en Markdown, índice del curso, repaso en pestañas (preguntas de opción múltiple,
 * tarjetas de memoria, casos de trabajo y ejercicios, incluidos los autoevaluables que se copian a un compilador
 * con el enunciado y el caso esperado, nunca con la solución), marcar como completada, navegación anterior y
 * siguiente, y apuntes vinculados a la lección en el módulo de Notas.
 */
import { api } from './api.js';
import { montarCursos } from './cursos-comun.js';
import { TRAZOS, avisar, barraAvance, h, icono, mensajeError, numeroParametro, reemplazar } from './dom.js';
import { renderizar } from './markdown.js';

const PESTANAS = [
  { clave: 'preguntas', texto: 'Preguntas', tipos: ['PREGUNTA'] },
  { clave: 'tarjetas', texto: 'Tarjetas', tipos: ['TARJETA'] },
  { clave: 'casos', texto: 'Casos', tipos: ['CASO'] },
  { clave: 'ejercicios', texto: 'Ejercicios', tipos: ['EJERCICIO', 'AUTOEVALUABLE'] }
];

const vista = { leccion: null, contenedor: null, pestana: null, notas: [] };

function pregunta(elemento, indice) {
  const nombre = `pregunta-${indice}`;
  const resultado = h('div', { class: 'repaso__resultado', 'aria-live': 'polite' });
  const opciones = elemento.opciones.map((opcion, posicion) => {
    const radio = h('input', { type: 'radio', name: nombre, value: String(posicion) });
    return h('label', { class: 'opcion-repaso' }, radio, h('span', {}, opcion.texto));
  });
  const formulario = h('form', { class: 'repaso__tarjeta' },
    h('fieldset', {},
      h('legend', { class: 'repaso__enunciado' }, `${indice + 1}. ${elemento.enunciado}`),
      opciones),
    h('div', { class: 'acciones-fila acciones-fila--izquierda' },
      h('button', { type: 'submit', class: 'boton boton--secundario boton--chico' }, 'Revisar')),
    resultado);
  formulario.addEventListener('submit', (evento) => {
    evento.preventDefault();
    const elegida = new FormData(formulario).get(nombre);
    if (elegida === null) {
      reemplazar(resultado, h('p', { class: 'texto-tenue' }, 'Elige una opción.'));
      return;
    }
    const correcta = elemento.opciones.findIndex((opcion) => opcion.correcta);
    opciones.forEach((etiqueta, posicion) => {
      etiqueta.classList.toggle('opcion-repaso--correcta', posicion === correcta);
      etiqueta.classList.toggle('opcion-repaso--incorrecta', String(posicion) === elegida && posicion !== correcta);
    });
    reemplazar(resultado,
      h('p', { class: String(correcta) === elegida ? 'repaso__veredicto repaso__veredicto--bien' : 'repaso__veredicto repaso__veredicto--mal' },
        String(correcta) === elegida ? '✔ Correcto' : '✘ No es esa'),
      elemento.explicacion && h('div', { class: 'md repaso__explicacion' }, renderizar(elemento.explicacion)));
  });
  return formulario;
}

function revelable(elemento, indice, { textoBoton, clase }) {
  const respuesta = h('div', { class: 'md repaso__respuesta', hidden: true }, renderizar(elemento.respuesta ?? ''));
  const boton = h('button', { type: 'button', class: 'boton boton--secundario boton--chico', 'aria-expanded': 'false' }, textoBoton);
  boton.addEventListener('click', () => {
    const abierta = respuesta.hidden;
    respuesta.hidden = !abierta;
    boton.setAttribute('aria-expanded', String(abierta));
    boton.textContent = abierta ? 'Ocultar' : textoBoton;
  });
  return h('article', { class: `repaso__tarjeta ${clase}` },
    h('span', { class: 'texto-tenue repaso__numero' }, `${indice + 1}`),
    h('div', { class: 'md repaso__enunciado' }, renderizar(elemento.enunciado)),
    h('div', { class: 'acciones-fila acciones-fila--izquierda' }, boton),
    respuesta);
}

async function copiar(codigo, boton) {
  try {
    await navigator.clipboard.writeText(codigo);
    boton.textContent = 'Copiado ✓';
    setTimeout(() => {
      boton.textContent = 'Copiar';
    }, 2000);
  } catch {
    avisar('No se pudo copiar; selecciona el código y cópialo manualmente.', true);
  }
}

function ejercicio(elemento) {
  if (elemento.tipo === 'EJERCICIO') {
    return h('article', { class: 'repaso__tarjeta' },
      h('span', { class: 'chip-mini' }, 'Ejercicio'),
      h('div', { class: 'md repaso__enunciado' }, renderizar(elemento.enunciado)));
  }
  const boton = h('button', { type: 'button', class: 'boton boton--secundario boton--chico' }, 'Copiar');
  boton.addEventListener('click', () => copiar(elemento.codigo, boton));
  return h('article', { class: 'repaso__tarjeta' },
    h('div', { class: 'seccion-titulo' },
      h('span', { class: 'chip-mini chip-mini--azul' }, 'Autoevaluable'),
      boton),
    elemento.enunciado && h('div', { class: 'md repaso__enunciado' }, renderizar(elemento.enunciado)),
    h('pre', { class: 'md-codigo codigo-ejercicio' }, h('code', {}, elemento.codigo)),
    h('p', { class: 'texto-tenue' }, 'Pégalo en tu compilador, implementa el método y ejecuta el main: cada caso imprime ✔ o ✘.'));
}

function contenidoPestana(clave, elementos) {
  if (clave === 'preguntas') {
    return elementos.map(pregunta);
  }
  if (clave === 'tarjetas') {
    return h('div', { class: 'rejilla-tarjetas-repaso' },
      elementos.map((elemento, indice) => revelable(elemento, indice, { textoBoton: 'Voltear', clase: 'repaso__tarjeta--memoria' })));
  }
  if (clave === 'casos') {
    return elementos.map((elemento, indice) => revelable(elemento, indice, { textoBoton: 'Ver cómo lo resolvería', clase: '' }));
  }
  return elementos.map(ejercicio);
}

function repaso(leccion) {
  const disponibles = PESTANAS
    .map((pestana) => ({ ...pestana, elementos: leccion.repaso.filter((elemento) => pestana.tipos.includes(elemento.tipo)) }))
    .filter((pestana) => pestana.elementos.length > 0);
  if (disponibles.length === 0) {
    return null;
  }
  const activa = disponibles.find((pestana) => pestana.clave === vista.pestana) ?? disponibles[0];
  const panel = h('div', { class: 'repaso__panel', role: 'tabpanel', id: 'repaso-panel', 'aria-labelledby': `pestana-${activa.clave}` },
    contenidoPestana(activa.clave, activa.elementos));
  const botones = disponibles.map((pestana) => h('button', {
    type: 'button',
    role: 'tab',
    id: `pestana-${pestana.clave}`,
    class: pestana === activa ? 'pestana pestana--activa' : 'pestana',
    'aria-selected': String(pestana === activa),
    'aria-controls': 'repaso-panel',
    tabindex: pestana === activa ? '0' : '-1',
    onclick: () => {
      vista.pestana = pestana.clave;
      const nuevo = repaso(leccion);
      seccion.replaceWith(nuevo);
      nuevo.querySelector('[aria-selected="true"]').focus();
    }
  }, pestana.texto, h('span', { class: 'contador' }, String(pestana.elementos.length))));
  const lista = h('div', { class: 'pestanas pestanas--nota', role: 'tablist', 'aria-label': 'Tipos de repaso' }, botones);
  lista.addEventListener('keydown', (evento) => {
    const actual = botones.indexOf(document.activeElement);
    if (actual < 0 || !['ArrowRight', 'ArrowLeft'].includes(evento.key)) {
      return;
    }
    const siguiente = (actual + (evento.key === 'ArrowRight' ? 1 : -1) + botones.length) % botones.length;
    botones[siguiente].click();
  });
  const seccion = h('section', { class: 'panel repaso', 'aria-labelledby': 'repaso-titulo' },
    h('h2', { id: 'repaso-titulo' }, 'Repaso'),
    lista,
    panel);
  return seccion;
}

async function marcar() {
  try {
    vista.leccion = await api(`/lecciones/${vista.leccion.id}/completada`, {
      metodo: 'PUT',
      cuerpo: { completada: !vista.leccion.completada }
    });
    if (vista.leccion.completada && vista.leccion.siguienteId) {
      avisar('Lección completada. ¡Vamos con la siguiente!');
    } else if (vista.leccion.completada) {
      avisar('Lección completada.');
    }
    pintar();
  } catch (error) {
    avisar(mensajeError(error), true);
  }
}

async function nuevaNota() {
  const leccion = vista.leccion;
  try {
    const nota = await api('/notas', {
      metodo: 'POST',
      cuerpo: { titulo: `${leccion.numero}. ${leccion.titulo}`, contenido: `# ${leccion.titulo}\n\n`, leccionId: leccion.id }
    });
    window.location.href = `notas.html?nota=${nota.id}`;
  } catch (error) {
    avisar(mensajeError(error), true);
  }
}

function apuntes() {
  return h('section', { class: 'panel', 'aria-labelledby': 'apuntes-titulo' },
    h('div', { class: 'seccion-titulo' },
      h('h2', { id: 'apuntes-titulo', class: 'panel__titulo' }, 'Mis apuntes'),
      h('button', { type: 'button', class: 'boton boton--secundario boton--chico', onclick: nuevaNota }, '+ Nota')),
    vista.notas.length === 0
      ? h('p', { class: 'texto-tenue' }, 'Tus notas de esta lección aparecerán aquí.')
      : h('div', { class: 'notas-vinculadas' }, vista.notas.map((nota) => h('a', { class: 'nota-vinculada', href: `notas.html?nota=${nota.id}` },
        icono(TRAZOS.nota, 16), h('span', {}, nota.titulo)))));
}

function indice(leccion) {
  return h('nav', { class: 'panel indice-leccion', 'aria-label': 'Lecciones del curso' },
    h('h2', { class: 'panel__titulo' }, 'Lecciones'),
    h('ol', { class: 'temario__lista' }, leccion.indice.map((otra) => h('li', {},
      h('a', {
        class: `fila-leccion fila-leccion--compacta${otra.completada ? ' fila-leccion--hecha' : ''}${otra.id === leccion.id ? ' fila-leccion--actual' : ''}`,
        href: `leccion.html?id=${otra.id}`,
        'aria-current': otra.id === leccion.id ? 'page' : null
      },
      h('span', { class: 'fila-leccion__marca', 'aria-hidden': 'true' }, otra.completada ? '✓' : String(otra.numero)),
      h('span', { class: 'fila-leccion__titulo' }, otra.titulo,
        h('span', { class: 'solo-lectores' }, otra.completada ? ' (completada)' : '')))))));
}

function pintar() {
  const leccion = vista.leccion;
  const hechas = leccion.indice.filter((otra) => otra.completada).length;
  const avance = Math.round((hechas * 100) / leccion.total);
  reemplazar(vista.contenedor,
    h('header', { class: 'encabezado' },
      h('div', { class: 'encabezado__titulos' },
        h('span', { class: 'encabezado__ruta' },
          h('a', { href: `curso.html?id=${leccion.cursoId}` }, leccion.cursoTitulo),
          ` / ${leccion.seccion ? `${leccion.seccion} · ` : ''}Lección ${leccion.numero} de ${leccion.total}${leccion.minutos ? ` · ${leccion.minutos} min` : ''}`),
        h('h1', {}, leccion.titulo),
        h('div', { class: 'encabezado__avance' },
          barraAvance(avance, { etiqueta: 'Avance del curso' }),
          h('span', { class: 'texto-tenue' }, `${hechas} de ${leccion.total} lecciones`))),
      h('div', { class: 'encabezado__acciones' },
        h('button', {
          type: 'button',
          class: leccion.completada ? 'boton boton--secundario' : 'boton boton--primario',
          'aria-pressed': String(leccion.completada),
          onclick: marcar
        }, leccion.completada ? '✓ Completada' : 'Marcar como completada'))),
    h('div', { class: 'leccion-cuerpo' },
      h('div', { class: 'leccion-principal' },
        h('article', { class: 'panel md contenido-leccion' }, renderizar(leccion.contenido)),
        repaso(leccion),
        h('nav', { class: 'navegacion-leccion', 'aria-label': 'Navegación entre lecciones' },
          leccion.anteriorId
            ? h('a', { class: 'boton boton--secundario', href: `leccion.html?id=${leccion.anteriorId}` }, '← Anterior')
            : h('span', {}),
          leccion.siguienteId
            ? h('a', { class: 'boton boton--azul', href: `leccion.html?id=${leccion.siguienteId}` }, 'Siguiente →')
            : h('a', { class: 'boton boton--azul', href: `curso.html?id=${leccion.cursoId}` }, 'Volver al curso'))),
      h('div', { class: 'leccion-lado' }, indice(leccion), apuntes())));
  document.title = `${leccion.titulo} · YiSoft Core`;
}

async function iniciar() {
  await montarCursos({ activo: 'leccion' });
  vista.contenedor = document.getElementById('principal');
  const id = numeroParametro('id');
  try {
    const [leccion, notas] = await Promise.all([api(`/lecciones/${id}`), api(`/notas?leccionId=${id}&tamano=100`)]);
    vista.leccion = leccion;
    vista.notas = notas.contenido;
    pintar();
  } catch (error) {
    reemplazar(vista.contenedor, h('p', { class: 'panel vacio' }, mensajeError(error)),
      h('a', { class: 'boton boton--secundario', href: 'cursos.html' }, 'Volver a cursos'));
  }
  vista.contenedor.removeAttribute('aria-busy');
}

iniciar();
