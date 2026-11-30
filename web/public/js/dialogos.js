/**
 * Diálogos modales nativos (<dialog>): formularios cortos, confirmaciones y la justificación obligatoria
 * al regresar o bloquear un ítem. Cada función devuelve una promesa con la respuesta o null si se cancela.
 */
import { h } from './dom.js';

function mostrar(dialogo) {
  document.body.append(dialogo);
  dialogo.addEventListener('close', () => dialogo.remove());
  dialogo.showModal();
}

function campoFormulario(campo) {
  const comunes = { name: campo.nombre, required: campo.requerido ?? false, maxlength: campo.maximo };
  let control;
  if (campo.tipo === 'textarea') {
    control = h('textarea', { ...comunes, rows: campo.filas ?? 4, placeholder: campo.placeholder });
    control.value = campo.valor ?? '';
  } else if (campo.tipo === 'select') {
    control = h('select', comunes, campo.opciones.map((opcion) => h('option', { value: opcion.valor }, opcion.texto)));
    control.value = String(campo.valor ?? campo.opciones[0]?.valor ?? '');
  } else {
    control = h('input', { ...comunes, type: campo.tipo ?? 'text', placeholder: campo.placeholder });
    control.value = campo.valor ?? '';
  }
  return h('label', { class: 'campo campo--claro' }, campo.etiqueta, control);
}

export function abrirFormulario({ titulo, subtitulo, descripcion, campos, textoConfirmar = 'Guardar' }) {
  return new Promise((resolver) => {
    let resultado = null;
    const formulario = h('form', { method: 'dialog' },
      h('div', {},
        subtitulo && h('span', { class: 'dialogo__subtitulo' }, subtitulo),
        h('h2', {}, titulo)),
      descripcion && h('p', {}, descripcion),
      campos.map(campoFormulario),
      h('div', { class: 'acciones-fila' },
        h('button', { type: 'button', class: 'boton boton--secundario', onclick: () => dialogo.close() }, 'Cancelar'),
        h('button', { type: 'submit', class: 'boton boton--primario' }, textoConfirmar)));
    const dialogo = h('dialog', { class: 'dialogo' }, formulario);
    formulario.addEventListener('submit', () => {
      resultado = Object.fromEntries(new FormData(formulario));
    });
    dialogo.addEventListener('close', () => resolver(resultado));
    mostrar(dialogo);
    formulario.querySelector('input, textarea, select')?.focus();
  });
}

export function confirmar({ titulo, mensaje, textoConfirmar = 'Confirmar' }) {
  return new Promise((resolver) => {
    let aceptado = false;
    const formulario = h('form', { method: 'dialog' },
      h('h2', {}, titulo),
      h('p', {}, mensaje),
      h('div', { class: 'acciones-fila' },
        h('button', { type: 'button', class: 'boton boton--secundario', onclick: () => dialogo.close() }, 'Cancelar'),
        h('button', { type: 'submit', class: 'boton boton--azul' }, textoConfirmar)));
    const dialogo = h('dialog', { class: 'dialogo' }, formulario);
    formulario.addEventListener('submit', () => {
      aceptado = true;
    });
    dialogo.addEventListener('close', () => resolver(aceptado));
    mostrar(dialogo);
  });
}

export function pedirJustificacion({ transicion, aBloqueado, contexto }) {
  return new Promise((resolver) => {
    let justificacion = null;
    const texto = h('textarea', {
      name: 'justificacion',
      rows: 4,
      required: true,
      maxlength: 2000,
      placeholder: aBloqueado
        ? 'Ej. Esperando accesos de QA por parte de infraestructura.'
        : 'Ej. QA encontró un error en la paginación; hay que corregirlo.'
    });
    const confirmarCambio = h('button', { type: 'submit', class: 'boton boton--primario', disabled: true },
      'Confirmar cambio');
    texto.addEventListener('input', () => {
      confirmarCambio.disabled = texto.value.trim().length === 0;
    });
    const formulario = h('form', { method: 'dialog' },
      h('div', {},
        h('span', { class: 'dialogo__subtitulo' }, transicion),
        h('h2', {}, aBloqueado ? '¿Por qué se bloquea?' : '¿Por qué se regresa?')),
      contexto && h('p', {}, contexto),
      h('label', { class: 'campo campo--claro' }, 'Justificación (obligatoria)', texto),
      h('p', {}, 'Se guarda como comentario en el ítem, con la fecha y el cambio de estado.'),
      h('div', { class: 'acciones-fila' },
        h('button', { type: 'button', class: 'boton boton--secundario', onclick: () => dialogo.close() }, 'Cancelar'),
        confirmarCambio));
    const dialogo = h('dialog', { class: 'dialogo', 'aria-label': 'Justificación del cambio de estado' }, formulario);
    formulario.addEventListener('submit', () => {
      justificacion = texto.value.trim();
    });
    dialogo.addEventListener('close', () => resolver(justificacion || null));
    mostrar(dialogo);
    texto.focus();
  });
}
