package com.yisoft.backlog.reunion;

import java.time.LocalDate;
import java.time.temporal.IsoFields;
import java.util.List;

/**
 * Tipos de reunión con su nombre, las secciones de su plantilla y el título que se genera por defecto.
 */
public enum TipoReunion {

    DAILY("Daily", List.of("Ayer", "Hoy", "Bloqueos")),
    WEEKLY("Weekly", List.of("Logros", "Pendientes", "Acuerdos")),
    PUNTUAL("Reunión puntual", List.of("Asistentes", "Temas", "Acuerdos")),
    UNO_A_UNO("1 a 1", List.of("Temas", "Acciones", "Para la próxima"));

    private static final String[] DIAS = {"lun", "mar", "mié", "jue", "vie", "sáb", "dom"};
    private static final String[] MESES = {"ene", "feb", "mar", "abr", "may", "jun", "jul", "ago", "sep", "oct",
            "nov", "dic"};

    private final String nombre;
    private final List<String> secciones;

    TipoReunion(String nombre, List<String> secciones) {
        this.nombre = nombre;
        this.secciones = secciones;
    }

    public String nombre() {
        return nombre;
    }

    public List<String> secciones() {
        return secciones;
    }

    public boolean admiteSeccion(String seccion) {
        return secciones.contains(seccion);
    }

    public String tituloPorDefecto(LocalDate fecha) {
        String dia = DIAS[fecha.getDayOfWeek().getValue() - 1];
        String mes = MESES[fecha.getMonthValue() - 1];
        return switch (this) {
            case DAILY -> "Daily · " + dia + " " + fecha.getDayOfMonth() + " " + mes;
            case WEEKLY -> "Weekly · semana " + fecha.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR);
            default -> nombre + " · " + fecha.getDayOfMonth() + " " + mes;
        };
    }
}
