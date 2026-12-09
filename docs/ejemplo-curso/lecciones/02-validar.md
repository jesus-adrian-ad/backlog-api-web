---
id: validar-records
titulo: Validar en el constructor compacto
seccion: Fundamentos
minutos: 20
---

El constructor compacto corre antes de asignar los componentes: es el lugar para normalizar y validar.

## Repaso

:::ejercicio nivel=basico
Agrega a `ClienteResponse` una validación que rechace un `id` vacío. Caso esperado:
`new ClienteResponse(" ", "Ana")` lanza `IllegalArgumentException` con el mensaje «id obligatorio».
:::

:::autoevaluable categoria=estructuras nivel=intermedio
Implementa `normalizar` y ejecuta el `main`: cada caso imprime ✔ o ✘.
```java
/**
 * Normaliza la clave de un cliente que llega del servicio legado.
 * Reglas: quita espacios a los lados, pasa a mayúsculas y rellena con ceros a la izquierda hasta 10
 * caracteres. Si la clave es nula o queda vacía, lanza IllegalArgumentException.
 */
public class Ejercicio {

    static String normalizar(String clave) {
        throw new UnsupportedOperationException("Implementa este método");
    }

    public static void main(String[] args) {
        verificar("abc12", "00000ABC12");
        verificar("  9 ", "0000000009");
        verificar("ABCDEFGHIJ", "ABCDEFGHIJ");
        verificarError(null);
        verificarError("   ");
    }

    static void verificar(String entrada, String esperado) {
        try {
            String obtenido = normalizar(entrada);
            System.out.println((esperado.equals(obtenido) ? "✔ " : "✘ ") + "normalizar(\"" + entrada + "\") = " + obtenido);
        } catch (RuntimeException e) {
            System.out.println("✘ normalizar(\"" + entrada + "\") lanzó " + e);
        }
    }

    static void verificarError(String entrada) {
        try {
            normalizar(entrada);
            System.out.println("✘ normalizar(" + entrada + ") debía lanzar IllegalArgumentException");
        } catch (IllegalArgumentException e) {
            System.out.println("✔ normalizar(" + entrada + ") rechazada");
        } catch (RuntimeException e) {
            System.out.println("✘ normalizar(" + entrada + ") lanzó " + e);
        }
    }
}
```
:::
