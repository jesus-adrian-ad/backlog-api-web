package com.yisoft.backlog.reunion;

import java.time.LocalDate;
import java.time.temporal.IsoFields;
import java.util.List;

/**
 * Tipos de reunión con su nombre, las secciones comunes que se llevan por proyecto y el título que se genera por defecto.
 */
public enum TipoReunion {

    DAILY("Daily"),
    WEEKLY("Weekly"),
    PUNTUAL("Reunión puntual"),
    UNO_A_UNO("1 a 1");

    public static final List<String> SECCIONES = List.of("Logros", "Acuerdos", "Pendientes", "Bloqueos");

    private static final String[] DIAS = {"lun", "mar", "mié", "jue", "vie", "sáb", "dom"};
    private static final String[] MESES = {"ene", "feb", "mar", "abr", "may", "jun", "jul", "ago", "sep", "oct",
            "nov", "dic"};

    private final String nombre;

    TipoReunion(String nombre) {
        this.nombre = nombre;
    }

    public String nombre() {
        return nombre;
    }

    public static boolean admiteSeccion(String seccion) {
        return SECCIONES.contains(seccion);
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
