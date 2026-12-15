package com.yisoft.backlog.reunion;

import com.yisoft.backlog.common.error.RecursoNoEncontradoException;
import com.yisoft.backlog.common.error.RegistroInvalidoException;
import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Casos de uso de reuniones: listar y buscar, crear con la plantilla de su tipo (el daily del día y el weekly de la
 * semana no se duplican), renombrar, eliminar y gestionar los puntos de cada sección.
 */
@Service
@RequiredArgsConstructor
public class ReunionService {

    private final ReunionRepository reunionRepository;
    private final ReunionMapper reunionMapper;
    private final Clock clock;

    @Transactional(readOnly = true)
    public List<ReunionResumenResponse> buscar(TipoReunion tipo, String texto) {
        List<Reunion> reuniones = tipo == null
                ? reunionRepository.findAllByOrderByFechaDescIdDesc()
                : reunionRepository.findAllByTipoOrderByFechaDescIdDesc(tipo);
        String consulta = texto == null ? "" : texto.strip().toLowerCase(Locale.ROOT);
        return reunionMapper.aResumenes(reuniones.stream().filter(r -> coincide(r, consulta)).toList());
    }

    @Transactional(readOnly = true)
    public ReunionResponse consultar(Long id) {
        return reunionMapper.aResponse(obtener(id));
    }

    @Transactional
    public ReunionCreada crear(ReunionRequest solicitud) {
        LocalDate fecha = solicitud.fecha() != null ? solicitud.fecha() : LocalDate.now(clock);
        Optional<Reunion> existente = periodica(solicitud.tipo(), fecha);
        if (existente.isPresent()) {
            return new ReunionCreada(reunionMapper.aResponse(existente.get()), false);
        }
        String titulo = solicitud.titulo() == null || solicitud.titulo().isBlank()
                ? solicitud.tipo().tituloPorDefecto(fecha)
                : solicitud.titulo().strip();
        Reunion reunion = reunionRepository.save(new Reunion(solicitud.tipo(), titulo, fecha));
        return new ReunionCreada(reunionMapper.aResponse(reunion), true);
    }

    @Transactional
    public ReunionResponse actualizar(Long id, ReunionActualizarRequest solicitud) {
        Reunion reunion = obtener(id);
        reunion.renombrar(solicitud.titulo().strip(), solicitud.fecha());
        return reunionMapper.aResponse(reunion);
    }

    @Transactional
    public void eliminar(Long id) {
        reunionRepository.delete(obtener(id));
    }

    @Transactional
    public ReunionResponse agregarPunto(Long id, PuntoRequest solicitud) {
        Reunion reunion = obtener(id);
        if (!reunion.getTipo().admiteSeccion(solicitud.seccion())) {
            throw new RegistroInvalidoException("La sección no existe en este tipo de reunión.");
        }
        if (reunion.total() >= Reunion.MAXIMO_PUNTOS) {
            throw new RegistroInvalidoException("Una reunión admite como máximo " + Reunion.MAXIMO_PUNTOS + " puntos.");
        }
        reunion.agregarPunto(solicitud.seccion(), solicitud.texto().strip(),
                solicitud.nivel() == null ? 0 : solicitud.nivel());
        reunionRepository.flush();
        return reunionMapper.aResponse(reunion);
    }

    @Transactional
    public ReunionResponse editarPunto(Long id, Long puntoId, PuntoActualizarRequest solicitud) {
        Reunion reunion = obtener(id);
        String texto = solicitud.texto() == null ? null : solicitud.texto().strip();
        if (texto != null && texto.isEmpty()) {
            throw new RegistroInvalidoException("El texto del punto no puede estar vacío.");
        }
        punto(reunion, puntoId).editar(texto, solicitud.hecho(), solicitud.nivel());
        return reunionMapper.aResponse(reunion);
    }

    @Transactional
    public ReunionResponse eliminarPunto(Long id, Long puntoId) {
        Reunion reunion = obtener(id);
        reunion.getPuntos().remove(punto(reunion, puntoId));
        return reunionMapper.aResponse(reunion);
    }

    private Optional<Reunion> periodica(TipoReunion tipo, LocalDate fecha) {
        return switch (tipo) {
            case DAILY -> reunionRepository.findByTipoAndFecha(tipo, fecha);
            case WEEKLY -> {
                LocalDate lunes = fecha.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
                yield reunionRepository.findFirstByTipoAndFechaBetweenOrderByFechaAsc(tipo, lunes, lunes.plusDays(6));
            }
            default -> Optional.empty();
        };
    }

    private Reunion obtener(Long id) {
        return reunionRepository.findWithPuntosById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("La reunión " + id + " no existe."));
    }

    private static PuntoReunion punto(Reunion reunion, Long puntoId) {
        return reunion.getPuntos().stream().filter(p -> p.getId().equals(puntoId)).findFirst()
                .orElseThrow(() -> new RecursoNoEncontradoException("El punto " + puntoId + " no existe."));
    }

    private static boolean coincide(Reunion reunion, String consulta) {
        return consulta.isEmpty()
                || reunion.getTitulo().toLowerCase(Locale.ROOT).contains(consulta)
                || reunion.getPuntos().stream().anyMatch(p -> p.getTexto().toLowerCase(Locale.ROOT).contains(consulta));
    }
}
