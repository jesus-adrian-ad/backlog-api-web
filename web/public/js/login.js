/**
 * Pantalla de login: si ya hay una sesión recordada entra directo; si no, envía las credenciales.
 */
import { ApiError, iniciarSesion, refrescar } from './api.js';

const formulario = document.getElementById('formulario-login');
const alerta = document.getElementById('alerta-login');
const boton = document.getElementById('boton-entrar');

function irAInicio() {
  window.location.replace('inicio.html');
}

function mostrarError(mensaje) {
  alerta.textContent = mensaje;
  alerta.hidden = false;
}

async function entrar(evento) {
  evento.preventDefault();
  alerta.hidden = true;
  const datos = new FormData(formulario);
  boton.disabled = true;
  try {
    await iniciarSesion(datos.get('usuario').trim(), datos.get('password'), datos.get('recordar') === 'on');
    irAInicio();
  } catch (error) {
    const mensaje = error instanceof ApiError
      ? error.message
      : 'No se pudo conectar con el servidor. Intenta de nuevo.';
    mostrarError(mensaje);
    boton.disabled = false;
  }
}

refrescar().then(irAInicio, () => {
  formulario.hidden = false;
});
formulario.addEventListener('submit', entrar);
