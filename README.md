# Gestor de Backlog

Plataforma personal para gestionar el backlog de mis proyectos (trabajo, freelance y los espacios que agregue),
con la identidad visual de YiSoft Development.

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
- **Estados:** Backlog, En progreso, Bloqueado y Hecho. Se puede mover a cualquier estado; **regresar o bloquear
  exige justificación** y queda en la bitácora del ítem. El motivo vigente se muestra en la tarjeta del tablero.
- **Bitácora:** comentarios, stoppers y cambios de estado, del más reciente al más antiguo.
- **Vistas:** inicio con totales y vencidos, lista con filtros y paginación, tablero kanban; las tres funcionan
  para todo, un espacio o un proyecto.

## API (`/api/v1`)

| Recurso | Endpoints |
|---|---|
| Sesión | `POST /auth/login` · `POST /auth/refresh` · `POST /auth/logout` · `GET /usuarios/me` |
| Espacios | `GET /espacios?incluirArchivados` · `POST /espacios` · `PUT/DELETE /espacios/{id}` · `POST /espacios/{id}/restaurar` |
| Proyectos | `GET/POST /espacios/{id}/proyectos` · `GET/PUT/DELETE /proyectos/{id}` · `POST /proyectos/{id}/restaurar` |
| Ítems | `GET /items?espacioId&proyectoId&estado&prioridad&tipo&etiquetaId&q&incluirArchivados&orden&pagina&tamano` · `POST /proyectos/{id}/items` · `GET/PUT/DELETE /items/{id}` · `POST /items/{id}/restaurar` |
| Estado | `PATCH /items/{id}/estado` con `{ estado, justificacion }`; responde 422 si falta la justificación al regresar o bloquear |
| Checklist | `POST /items/{id}/checklist` · `PATCH/DELETE /items/{id}/checklist/{puntoId}` |
| Bitácora | `GET/POST /items/{id}/comentarios` (`stopper: true` para marcar impedimentos) |
| Etiquetas | `GET/POST /etiquetas` · `DELETE /etiquetas/{id}` |
| Dashboard | `GET /dashboard` |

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
  búsqueda, archivado y dashboard.

## Estructura

```
api/src/main/java/com/yisoft/backlog/
  auth/ usuario/ espacio/ proyecto/ item/ etiqueta/ comentario/ dashboard/   paquetes por feature
  config/ common/                                                           seguridad, errores, utilidades
api/src/main/resources/db/migration/                                        V1 a V3 (Flyway)
web/public/                                                                 páginas, css/ y js/
docker-compose.yml  .env.example
```
