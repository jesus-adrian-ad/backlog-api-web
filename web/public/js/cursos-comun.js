/**
 * Piezas compartidas del módulo de cursos: barra lateral (inicio, catálogo y rutas con su avance), alta de rutas,
 * importación de paquetes .zip de un curso o de una ruta completa con el resumen o los errores de formato, y textos de estado y ritmo de metas. En
 * celular la barra lateral se omite dentro de un curso o lección; la ruta de migas lleva de regreso.
 */
import { api, consulta } from './api.js';
import { abrirFormulario, informar } from './dialogos.js';
import { TRAZOS, avisar, formatearFecha, h, icono, mensajeError, reemplazar } from './dom.js';
import { montarModulo } from './layout.js';

export const TEXTO_ESTADO = {
  COMPLETADO: 'Completado',
  EN_CURSO: 'En curso',
  LISTO: 'Listo para empezar',
  PENDIENTE: 'Le faltan cursos previos'
};

export function textoMeta(meta) {
  if (!meta) {
    return null;
  }
  const fecha = formatearFecha(meta.meta);
  if (meta.leccionesRestantes === 0) {
    return `Meta ${fecha} · cumplida`;
  }
  if (meta.vencida) {
    return `Meta ${fecha} · vencida con ${meta.leccionesRestantes} lecciones pendientes`;
  }
  const lecciones = meta.leccionesPorSemana === 1 ? 'lección' : 'lecciones';
  return `Meta ${fecha} · ${meta.leccionesPorSemana} ${lecciones} por semana para llegar`;
}

export function claseMeta(meta) {
  if (!meta || meta.leccionesRestantes === 0) {
    return 'meta';
  }
  return meta.vencida || meta.leccionesPorSemana > 5 ? 'meta meta--riesgo' : 'meta';
}

export async function crearRuta() {
  const datos = await abrirFormulario({
    titulo: 'Nueva ruta',
    descripcion: 'Agrupa cursos del catálogo; el orden sale de los cursos previos de cada uno.',
    campos: [
      { nombre: 'nombre', etiqueta: 'Nombre', requerido: true, maximo: 120, placeholder: 'Backend Java senior' },
      { nombre: 'descripcion', etiqueta: 'Descripción (opcional)', tipo: 'textarea', maximo: 500, filas: 2 },
      { nombre: 'meta', etiqueta: 'Meta (opcional)', tipo: 'date' }
    ],
    textoConfirmar: 'Crear ruta'
  });
  if (!datos) {
    return;
  }
  try {
    const ruta = await api('/rutas', {
      metodo: 'POST',
      cuerpo: { nombre: datos.nombre, descripcion: datos.descripcion || null, meta: datos.meta || null }
    });
    window.location.href = `ruta.html?id=${ruta.id}`;
  } catch (error) {
    avisar(mensajeError(error), true);
  }
}

function resumenCurso({ curso, cambios }) {
  return {
    subtitulo: cambios.cursoNuevo ? 'Curso importado' : 'Curso actualizado',
    titulo: `${curso.titulo} · v${curso.version}`,
    mensaje: cambios.cursoNuevo
      ? `${curso.totalLecciones} lecciones listas para empezar.`
      : 'Tu avance se conservó en las lecciones que siguen existiendo.',
    lista: cambios.cursoNuevo ? [] : [
      `${cambios.nuevas} lecciones nuevas`,
      `${cambios.actualizadas} lecciones actualizadas`,
      `${cambios.eliminadas} lecciones eliminadas`,
      `${cambios.avanceConservado} lecciones completadas conservan su avance`
    ]
  };
}

function plural(cantidad, singular, varios) {
  return `${cantidad} ${cantidad === 1 ? singular : varios}`;
}

function resumenRuta({ ruta, rutaNueva, cursos }) {
  const suma = (campo) => cursos.reduce((total, { cambios }) => total + cambios[campo], 0);
  const nuevos = cursos.filter(({ cambios }) => cambios.cursoNuevo);
  const lecciones = cursos.reduce((total, { curso }) => total + curso.totalLecciones, 0);
  if (rutaNueva) {
    return {
      subtitulo: 'Ruta importada',
      titulo: ruta.nombre,
      mensaje: `${plural(cursos.length, 'curso', 'cursos')} y ${plural(lecciones, 'lección', 'lecciones')} listos para empezar.`,
      lista: ['El mapa se ordena por los cursos previos de cada curso.']
    };
  }
  return {
    subtitulo: 'Ruta actualizada',
    titulo: ruta.nombre,
    mensaje: 'Se agregaron los cursos nuevos y tu avance se conservó.',
    lista: [
      nuevos.length > 0
        ? `${plural(nuevos.length, 'curso nuevo', 'cursos nuevos')}: ${nuevos.map(({ curso }) => curso.titulo).join(', ')}`
        : 'Sin cursos nuevos',
      plural(cursos.length - nuevos.length, 'curso actualizado', 'cursos actualizados'),
      `${plural(suma('nuevas'), 'lección nueva', 'lecciones nuevas')} · ${plural(suma('eliminadas'), 'eliminada', 'eliminadas')}`,
      `${plural(suma('avanceConservado'), 'lección completada conserva', 'lecciones completadas conservan')} su avance`,
      ruta.meta ? 'Tu meta de la ruta no se modificó' : null
    ].filter(Boolean)
  };
}

export function irAlResultado({ ruta, cursos }) {
  window.location.href = ruta ? `ruta.html?id=${ruta.id}` : `curso.html?id=${cursos[0].curso.id}`;
}

export function importarPaquete(alTerminar = irAlResultado) {
  const selector = h('input', { type: 'file', accept: '.zip,application/zip', hidden: true });
  selector.addEventListener('change', async () => {
    const archivo = selector.files[0];
    selector.remove();
    if (!archivo) {
      return;
    }
    const formulario = new FormData();
    formulario.append('archivo', archivo);
    try {
      const resultado = await api('/cursos/importar', { metodo: 'POST', cuerpo: formulario });
      await informar(resultado.ruta ? resumenRuta(resultado) : resumenCurso(resultado.cursos[0]));
      alTerminar(resultado);
    } catch (error) {
      const errores = error?.problema?.errores;
      if (errores) {
        await informar({
          subtitulo: 'No se importó',
          titulo: error.message,
          mensaje: 'Corrige el paquete y vuelve a importarlo:',
          lista: Object.entries(errores).map(([ubicacion, texto]) => `${ubicacion} — ${texto}`)
        });
      } else {
        avisar(mensajeError(error), true);
      }
    }
  });
  document.body.append(selector);
  selector.click();
}

export async function montarCursos({ activo, rutaId = null }) {
  await montarModulo('cursos');
  const rutas = await api('/rutas');
  document.getElementById('lateral').classList.toggle('lateral--oculta-movil', ['curso', 'leccion'].includes(activo));
  const enlace = (texto, destino, actual) => h('a', {
    href: destino,
    class: actual ? 'lateral__enlace lateral__enlace--activo' : 'lateral__enlace',
    'aria-current': actual ? 'page' : null
  }, texto);
  reemplazar(document.getElementById('lateral'),
    h('div', { class: 'marca' },
      h('span', { class: 'marca__mark' },
        h('span', { class: 'marca__bracket' }, '<'), 'YiSoft', h('span', { class: 'marca__bracket' }, '/>')),
      h('span', { class: 'marca__etiqueta' }, 'Cursos')),
    h('nav', { class: 'lateral__nav', 'aria-label': 'Secciones' },
      enlace('Inicio', 'cursos.html', activo === 'inicio'),
      enlace('Catálogo de cursos', 'cursos.html#catalogo', false)),
    h('nav', { class: 'lateral__nav', 'aria-label': 'Rutas' },
      h('span', { class: 'lateral__seccion' }, 'Rutas'),
      rutas.length === 0 && h('p', { class: 'arbol__vacio' }, 'Aún no tienes rutas.'),
      rutas.map((ruta) => {
        const relleno = h('span', { class: 'ruta-mini__relleno' });
        relleno.style.setProperty('width', `${ruta.avance}%`);
        return h('a', {
          href: `ruta.html${consulta({ id: ruta.id })}`,
          class: ruta.id === rutaId ? 'ruta-mini ruta-mini--activa' : 'ruta-mini',
          'aria-current': ruta.id === rutaId ? 'page' : null
        }, h('span', { class: 'ruta-mini__nombre' }, ruta.nombre),
        h('span', { class: 'ruta-mini__barra', 'aria-hidden': 'true' }, relleno),
        h('span', { class: 'solo-lectores' }, `${ruta.avance}% de avance`));
      }),
      h('button', { type: 'button', class: 'lateral__accion', onclick: crearRuta }, '+ Nueva ruta')),
    h('div', { class: 'arbol__pie' },
      h('button', { type: 'button', class: 'lateral__accion arbol__boton', onclick: () => importarPaquete() },
        icono(TRAZOS.subir, 16), 'Importar curso o ruta (.zip)')));
  return { rutas };
}
