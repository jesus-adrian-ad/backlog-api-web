# Formato de los paquetes de curso

Un curso se importa como un `.zip` desde **Cursos → Importar curso (.zip)**. Reimportar el mismo `id`
actualiza el curso y conserva el avance de las lecciones cuyo `id` sigue existiendo. El mismo formato sale
al exportar, así que un curso exportado se puede editar y volver a importar.

En `docs/ejemplo-curso/` hay un curso completo con los cinco tipos de repaso. Para probarlo, comprime el
contenido de esa carpeta:

```bash
cd docs/ejemplo-curso && zip -r ../ejemplo-formato.zip . && cd -
```

## Estructura

```
curso.md
lecciones/
  01-records.md
  02-validar.md
```

- Se acepta también una carpeta raíz dentro del zip (`mi-curso/curso.md`, `mi-curso/lecciones/...`).
- Las lecciones se ordenan por nombre de archivo; por eso el prefijo `01-`, `02-`.
- Solo UTF-8. Límites: 500 archivos, 2 MB por archivo, 20 MB en total.

## curso.md

```markdown
---
id: spring-boot-produccion
titulo: Spring Boot de producción
version: 1.2
previos: [java-moderno, sql-db2]
---

Descripción libre del curso (texto).
```

| Campo | Regla |
|---|---|
| `id` | Obligatorio. Minúsculas, números y guiones, hasta 80 caracteres. Identifica el curso al reimportar. |
| `titulo` | Obligatorio, hasta 200 caracteres. |
| `version` | Obligatorio. Texto libre; se muestra como `v1.2` y da nombre al exportado. |
| `previos` | Opcional. `id` de cursos sugeridos antes; pueden importarse después. No se permiten ciclos. |

Los previos solo ordenan el mapa de las rutas: ningún curso queda bloqueado.

## Lección

```markdown
---
id: capas
titulo: Capas y responsabilidades
seccion: Arquitectura
minutos: 20
---

Contenido en Markdown: párrafos, listas, tablas, citas y bloques de código.

## Repaso

:::pregunta
...
:::
```

| Campo | Regla |
|---|---|
| `id` | Obligatorio, mismo formato que el del curso y único dentro del curso. Cambiarlo reinicia el avance de la lección. |
| `titulo` | Obligatorio, hasta 200 caracteres. |
| `seccion` | Opcional, hasta 120 caracteres. Lecciones seguidas con la misma sección se agrupan en el temario. |
| `minutos` | Opcional, número entero. |

No repitas el título como `#` al inicio del contenido: la página ya lo muestra.

## Repaso

Todo lo que va después de `## Repaso` son bloques `:::tipo` … `:::`. Una lección puede tener cualquier
cantidad de bloques de cualquier tipo, o ninguno.

| Tipo | Pestaña | Contenido |
|---|---|---|
| `pregunta` | Preguntas | Enunciado, de 2 opciones en adelante con `- [ ]`, exactamente una `- [x]`, y explicación opcional en líneas `>`. |
| `tarjeta` | Tarjetas | Frente, una línea `---` y reverso. |
| `caso` | Casos | Situación de trabajo, una línea `---` y cómo se resolvería. |
| `ejercicio` | Ejercicios | Enunciado libre con el caso esperado. Puede llevar bloques de código de apoyo. |
| `autoevaluable` | Ejercicios | Enunciado opcional y exactamente un bloque ```` ```java ```` que se copia a un compilador. |

### Regla de los ejercicios

Los ejercicios y autoevaluables **nunca traen la solución**: solo el Javadoc con las reglas y el caso de uso
esperado. El autoevaluable es una clase completa que compila tal cual:

- Javadoc de la clase con las reglas.
- El método a implementar, vacío (`throw new UnsupportedOperationException(...)`).
- Un `main` que ejecuta los casos y imprime ✔ o ✘ por cada uno.

## Errores de importación

Si el paquete no es válido no se importa nada y se listan hasta 50 errores con su ubicación
(`archivo:línea`), por ejemplo:

```
lecciones/01-records.md:22 — La pregunta necesita al menos 2 opciones «- [ ]» y exactamente una correcta «- [x]»
```
