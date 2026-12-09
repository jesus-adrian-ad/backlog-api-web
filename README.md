# YiSoft Core

Mi núcleo personal de herramientas, con la identidad visual de YiSoft Development. Hoy tiene tres módulos,
a los que se entra desde el riel de la izquierda (en celular, la barra inferior):

- **Backlog:** los proyectos de trabajo, freelance y los espacios que agregue.
- **Notas:** notas en Markdown organizadas en carpetas.
- **Cursos:** cursos de contenido propio, importados como paquetes .zip, agrupados en rutas de aprendizaje.

| Servicio | Tecnología | URL local |
|---|---|---|
| `web` | HTML, CSS y JavaScript (módulos ES, sin frameworks) servidos por Nginx | http://localhost:8081 |
| `api` | Java 25, Spring Boot 4.1, Spring Security (JWT), JPA, Flyway, MapStruct, Lombok | http://localhost:8080 |
| `db` | PostgreSQL 17 | `127.0.0.1:5432` |

Documentación de la API: http://localhost:8080/swagger-ui.html

## Arranque

1. Copia el archivo de variables y llena los valores:
   ```bash
   cp .env.example .env
   ```
   - `JWT_SECRET`: genera uno con `openssl rand -base64 48` (mínimo 32 bytes).
   - `BACKLOG_USUARIO` y `BACKLOG_PASSWORD` (mínimo 12 caracteres): el usuario se crea al primer arranque.
   - `ZONA_HORARIA`: define qué día es "hoy" para calcular ítems vencidos.
2. Levanta todo:
   ```bash
   docker compose up --build
   ```
3. Entra a http://localhost:8081 con el usuario del `.env`.

## Funcionalidad

- **Espacios → Proyectos → Ítems.** Trabajo y Freelance vienen creados; se agregan más desde la barra lateral
  o en *Administrar espacios*. Borrar es archivar: nada se pierde y se puede restaurar.
- **Ítems:** tipo, prioridad, estimación, fecha compromiso, etiquetas y checklist.
- **% de avance:** se calcula del checklist y se puede ajustar a mano en pasos de 5%. En Hecho vale 100%.
  Llegar a 100% sugiere moverlo a Hecho, y tener avance en Backlog sugiere pasarlo a En progreso; ninguno de
  los dos lo cambia solo. Se ve en la lista, el tablero, el detalle y el inicio (promedio por proyecto y espacio).
- **Estados:** Backlog, En progreso, Bloqueado y Hecho. Se puede mover a cualquier estado; **regresar o bloquear
  exige justificación** y queda en la bitácora del ítem. El motivo vigente se muestra en la tarjeta del tablero.
- **Bitácora:** comentarios, stoppers y cambios de estado, del más reciente al más antiguo.
- **Vistas:** inicio con totales, vencidos y avance; lista con pestañas Pendientes/Hechas, filtros y paginación;
  tablero kanban (Hecho muestra los últimos 7 días). Las tres funcionan para todo, un espacio o un proyecto.
- **Notas:** carpetas anidadas sin límite (crear, renombrar, mover, exportar, eliminar), editor Markdown con
  pestañas Editar | Vista previa, guardado automático, búsqueda en título y contenido, notas fijadas, vínculo
  opcional con un proyecto, ítem o lección (aparece en su detalle), exportar .md o .zip e importar archivos .md.
- **Cursos:** se importan como .zip con el [formato de cursos](docs/formato-curso.md), de un curso o de una ruta
  completa con todos sus cursos; reimportar conserva el avance y la meta de la ruta. Cada lección sigue la
  plantilla Explicación, ¿Por qué se usa?, ¿Qué resuelve?, Ejemplos, Lecciones aprendidas y Recursos externos,
  con repaso en pestañas (preguntas de entrevista, estructuras de datos, ejercicios de entrevista por nivel,
  tarjetas y casos; los autoevaluables se copian a un compilador y nunca traen la solución), apuntes en Notas
  y se marca como completada.
  Los cursos declaran previos (sugeridos, nunca bloquean) y se agrupan en **rutas** que se dibujan como mapa
  de nodos por niveles (lista por niveles en celular). Cursos y rutas pueden tener fecha meta: se muestra el
  ritmo necesario en lecciones por semana. Un curso se exporta de vuelta a .zip.

## API (`/api/v1`)

| Recurso | Endpoints |
|---|---|
| Sesión | `POST /auth/login` · `POST /auth/refresh` · `POST /auth/logout` · `GET /usuarios/me` |
| Espacios | `GET /espacios?incluirArchivados` · `POST /espacios` · `PUT/DELETE /espacios/{id}` · `POST /espacios/{id}/restaurar` |
| Proyectos | `GET/POST /espacios/{id}/proyectos` · `GET/PUT/DELETE /proyectos/{id}` · `POST /proyectos/{id}/restaurar` |
| Ítems | `GET /items?espacioId&proyectoId&estado(varios)&prioridad&tipo&etiquetaId&q&hechoDesde&incluirArchivados&orden&pagina&tamano` · `POST /proyectos/{id}/items` · `GET/PUT/DELETE /items/{id}` · `POST /items/{id}/restaurar` |
| Avance | `PUT /items/{id}/avance` con `{ manual }` (0–100 en pasos de 5; `null` vuelve al cálculo por checklist) |
| Estado | `PATCH /items/{id}/estado` con `{ estado, justificacion }`; responde 422 si falta la justificación al regresar o bloquear |
| Checklist | `POST /items/{id}/checklist` · `PATCH/DELETE /items/{id}/checklist/{puntoId}` |
| Bitácora | `GET/POST /items/{id}/comentarios` (`stopper: true` para marcar impedimentos) |
| Etiquetas | `GET/POST /etiquetas` · `DELETE /etiquetas/{id}` |
| Dashboard | `GET /dashboard` (incluye avance por espacio y por proyecto) |
| Carpetas | `GET/POST /carpetas` · `PUT/DELETE /carpetas/{id}` (eliminar borra subcarpetas y notas) |
| Notas | `GET /notas?carpetaId&incluirSubcarpetas&fijadas&q&proyectoId&itemId&leccionId&pagina&tamano` · `POST /notas` · `GET/PUT/DELETE /notas/{id}` · `PATCH /notas/{id}/fijada` |
| Cursos | `POST /cursos/importar` (multipart `archivo`, .zip de un curso o de una ruta, hasta 5 MB) · `GET /cursos` · `GET/DELETE /cursos/{id}` · `PUT /cursos/{id}/meta` · `PUT /cursos/{id}/previos` · `GET /cursos/{id}/exportar` (.zip) |
| Lecciones | `GET /lecciones/{id}` · `PUT /lecciones/{id}/completada` con `{ completada }` |
| Rutas | `GET/POST /rutas` · `GET/PUT/DELETE /rutas/{id}` · `POST /rutas/{id}/cursos` · `DELETE /rutas/{id}/cursos/{cursoId}` |
| Archivos | `GET /notas/{id}/exportar` (.md) · `GET /notas/exportar?carpetaId` (.zip) · `POST /notas/importar?carpetaId` (multipart `archivos`, hasta 20 .md de 1 MB) |

Los errores responden con `ProblemDetail` (RFC 9457) y mensajes en español.

## Sesión y seguridad

- El access token JWT dura 15 min; el token de refresco viaja en una cookie `HttpOnly`, `SameSite=Strict`,
  limitada a `/api/v1/auth`, y en la base solo se guarda su hash.
- "Mantener sesión" hace la cookie persistente (7 días); si no, dura lo que el navegador.
- Cada refresh rota el token; si se reutiliza uno ya usado se revocan todas las sesiones.
- CORS solo para el origen del front. Nginx envía CSP, `nosniff`, `X-Frame-Options` y `Referrer-Policy`;
  el front construye el DOM sin `innerHTML`.

## Pruebas

Requieren Docker (Testcontainers levanta PostgreSQL):

```bash
cd api
mvn verify
```

- `EstadoItemTest`: regla de justificación en los 12 cambios de estado posibles.
- `AuthControllerIT`: login, validación, rotación y reutilización del token de refresco, logout.
- `ItemFlujoIT`: espacio → proyecto → ítem, regresos y bloqueos con justificación, stoppers, checklist,
  búsqueda, archivado, fecha de término, % de avance y dashboard.
- `NotaIT`: carpetas sin ciclos ni nombres repetidos, búsqueda con subcarpetas y fijadas, vínculo con ítems,
  exportación a .zip, importación de .md y eliminación en cascada.
- `FormatoCursoTest`: lectura de paquetes de curso y de ruta, los cinco tipos de repaso con nivel y categoría,
  errores con archivo y línea, y exportación de ida y vuelta.
- `CursoIT`: importación y reimportación conservando avance, paquetes de ruta completa (conservan avance y
  meta), lecciones, formato inválido, estados de las rutas y ciclos de previos, exportar y reimportar, ritmo de
  metas y notas vinculadas a lecciones.

## Estructura

```
api/src/main/java/com/yisoft/backlog/
  auth/ usuario/ espacio/ proyecto/ item/ etiqueta/ comentario/ dashboard/   paquetes por feature
  nota/                                                                     carpetas y notas
  curso/                                                                    cursos, lecciones y rutas
  config/ common/                                                           seguridad, errores, utilidades
api/src/main/resources/db/migration/                                        V1 a V8 (Flyway)
web/public/                                                                 páginas, css/ y js/
docs/                                                                       formato de cursos y curso de ejemplo
docker-compose.yml  .env.example
```
