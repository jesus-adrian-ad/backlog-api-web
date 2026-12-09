/**
 * Cliente HTTP de la API: adjunta el access token, renueva la sesión una vez ante un 401
 * usando la cookie de refresco, manda al login si la sesión ya no es válida
 * y expone los errores ProblemDetail como ApiError. Envía JSON o FormData y puede devolver archivos (Blob).
 */
import { API_URL } from './config.js';

const CLAVE_TOKEN = 'backlog.accessToken';

export const sesion = {
  guardar(token) {
    sessionStorage.setItem(CLAVE_TOKEN, token);
  },
  obtener() {
    return sessionStorage.getItem(CLAVE_TOKEN);
  },
  limpiar() {
    sessionStorage.removeItem(CLAVE_TOKEN);
  }
};

export class ApiError extends Error {
  constructor(status, problema) {
    super(problema?.detail ?? `Error ${status}`);
    this.name = 'ApiError';
    this.status = status;
    this.problema = problema;
  }
}

async function solicitar(ruta, { metodo = 'GET', cuerpo, autenticado = true, archivo = false } = {}) {
  const esFormulario = cuerpo instanceof FormData;
  const headers = { Accept: archivo ? '*/*' : 'application/json' };
  if (cuerpo !== undefined && !esFormulario) {
    headers['Content-Type'] = 'application/json';
  }
  const token = sesion.obtener();
  if (autenticado && token) {
    headers.Authorization = `Bearer ${token}`;
  }
  const respuesta = await fetch(`${API_URL}${ruta}`, {
    method: metodo,
    headers,
    credentials: 'include',
    body: cuerpo === undefined || esFormulario ? cuerpo : JSON.stringify(cuerpo)
  });
  if (archivo && respuesta.ok) {
    return respuesta.blob();
  }
  const esJson = respuesta.headers.get('Content-Type')?.includes('json');
  const datos = respuesta.status !== 204 && esJson ? await respuesta.json() : null;
  if (!respuesta.ok) {
    throw new ApiError(respuesta.status, datos);
  }
  return datos;
}

export async function iniciarSesion(usuario, password, recordar) {
  const datos = await solicitar('/auth/login', {
    metodo: 'POST',
    cuerpo: { usuario, password, recordar },
    autenticado: false
  });
  sesion.guardar(datos.accessToken);
  return datos;
}

export async function refrescar() {
  const datos = await solicitar('/auth/refresh', { metodo: 'POST', autenticado: false });
  sesion.guardar(datos.accessToken);
  return datos;
}

export async function cerrarSesion() {
  try {
    await solicitar('/auth/logout', { metodo: 'POST', autenticado: false });
  } finally {
    sesion.limpiar();
  }
}

export function irAlLogin() {
  sesion.limpiar();
  window.location.replace('index.html');
}

export async function api(ruta, opciones = {}) {
  try {
    return await solicitar(ruta, opciones);
  } catch (error) {
    if (!(error instanceof ApiError) || error.status !== 401 || opciones.autenticado === false) {
      throw error;
    }
    try {
      await refrescar();
    } catch {
      irAlLogin();
      throw error;
    }
    return solicitar(ruta, opciones);
  }
}

export function consulta(parametros) {
  const busqueda = new URLSearchParams();
  for (const [clave, valor] of Object.entries(parametros)) {
    const valores = Array.isArray(valor) ? valor : [valor];
    for (const unico of valores) {
      if (unico !== undefined && unico !== null && unico !== '' && unico !== false) {
        busqueda.append(clave, unico);
      }
    }
  }
  const texto = busqueda.toString();
  return texto ? `?${texto}` : '';
}

export async function descargar(ruta, nombre) {
  const contenido = await api(ruta, { archivo: true });
  const enlace = document.createElement('a');
  enlace.href = URL.createObjectURL(contenido);
  enlace.download = nombre;
  document.body.append(enlace);
  enlace.click();
  enlace.remove();
  setTimeout(() => URL.revokeObjectURL(enlace.href), 1000);
}
