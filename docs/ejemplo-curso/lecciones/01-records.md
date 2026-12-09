---
id: records
titulo: Records como DTO
seccion: Fundamentos
minutos: 15
---

Un **record** es una clase inmutable con constructor, accesores, `equals`, `hashCode` y `toString`
generados. Encaja como DTO de entrada y salida en un controlador.

```java
public record ClienteResponse(String id, String nombre) {
}
```

## Repaso

:::pregunta
¿Qué genera el compilador para un record?
- [ ] Setters para cada componente
- [x] Constructor canónico, accesores, equals, hashCode y toString
- [ ] Un constructor vacío para JPA
> Los componentes son finales: no hay setters ni constructor vacío.
:::

:::tarjeta
¿Por qué un record no sirve como entidad JPA?
---
JPA necesita un constructor sin argumentos y campos mutables para el proxy; el record no tiene ninguno.
:::

:::caso
En la migración de un servicio SOAP, el WSDL devuelve 14 campos y el front solo usa 4.
¿Cómo diseñas la respuesta del nuevo endpoint?
---
Un record con los 4 campos que consume el front y un mapper de MapStruct desde la respuesta completa;
así el contrato público no arrastra el modelo legado.
:::
