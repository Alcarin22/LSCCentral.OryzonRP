package com.taller.backend.security;
import com.taller.backend.entity.Rango;
import java.text.Normalizer;
import java.util.Locale;
public final class PermisosRango {
    private PermisosRango() {}
    public static int prioridad(Rango rango) {
        if (rango == null || rango.getNombre() == null) return 0;
        String nombre = Normalizer.normalize(rango.getNombre(), Normalizer.Form.NFD).replaceAll("\\p{M}", "").trim().toLowerCase(Locale.ROOT);
        return switch (nombre) {
            case "dueno" -> 7;
            case "jefe mecanico", "jefe de mecanica", "jefe seguridad", "jefe de seguridad" -> 6;
            case "encargado" -> 5;
            case "mecanico experimentado+", "mecanico experimentado +" -> 4;
            case "mecanico experimentado" -> 3;
            case "mecanico" -> 2;
            case "aprendiz", "seguridad" -> 1;
            default -> 0;
        };
    }
    public static boolean esAdmin(Rango rango) { return prioridad(rango) >= 6; }
}
