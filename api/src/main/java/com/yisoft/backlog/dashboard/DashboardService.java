package com.yisoft.backlog.dashboard;

import com.yisoft.backlog.espacio.EspacioResponse;
import com.yisoft.backlog.espacio.EspacioService;
import com.yisoft.backlog.item.ConteoEstado;
import com.yisoft.backlog.item.EstadoItem;
import com.yisoft.backlog.item.ItemFiltro;
import com.yisoft.backlog.item.ItemRepository;
import com.yisoft.backlog.item.ItemResumenResponse;
import com.yisoft.backlog.item.ItemService;
import com.yisoft.backlog.item.OrdenItems;
import com.yisoft.backlog.proyecto.ConteoProyectos;
import com.yisoft.backlog.proyecto.ProyectoRepository;
import java.time.Clock;
import java.time.LocalDate;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Arma el resumen de la pantalla de inicio: totales, conteos por espacio, ítems con fecha compromiso
 * más próxima (incluidos los vencidos) y bloqueados.
 */
@Service
@RequiredArgsConstructor
public class DashboardService {

    private static final int LIMITE_LISTAS = 8;

    private final EspacioService espacioService;
    private final ItemService itemService;
    private final ItemRepository itemRepository;
    private final ProyectoRepository proyectoRepository;
    private final Clock clock;

    @Transactional(readOnly = true)
    public DashboardResponse obtener() {
        Map<Long, Map<EstadoItem, Long>> conteos = conteosPorEspacio();
        Map<Long, Long> proyectos = proyectoRepository.contarActivosPorEspacio().stream()
                .collect(Collectors.toMap(ConteoProyectos::espacioId, ConteoProyectos::total));
        List<EspacioResponse> espaciosActivos = espacioService.listar(false);
        List<EspacioResumenResponse> espacios = espaciosActivos.stream()
                .map(espacio -> resumen(espacio, proyectos.getOrDefault(espacio.id(), 0L),
                        conteos.getOrDefault(espacio.id(), Map.of())))
                .toList();
        return new DashboardResponse(totales(espacios), espacios, proximos(), bloqueados());
    }

    private Map<Long, Map<EstadoItem, Long>> conteosPorEspacio() {
        Map<Long, Map<EstadoItem, Long>> conteos = new HashMap<>();
        for (ConteoEstado conteo : itemRepository.contarPorEspacioYEstado()) {
            conteos.computeIfAbsent(conteo.espacioId(), id -> new EnumMap<>(EstadoItem.class))
                    .put(conteo.estado(), conteo.total());
        }
        return conteos;
    }

    private TotalesResponse totales(List<EspacioResumenResponse> espacios) {
        long backlog = espacios.stream().mapToLong(EspacioResumenResponse::backlog).sum();
        long enProgreso = espacios.stream().mapToLong(EspacioResumenResponse::enProgreso).sum();
        long bloqueados = espacios.stream().mapToLong(EspacioResumenResponse::bloqueados).sum();
        long vencidos = itemRepository.contarVencidos(LocalDate.now(clock), EstadoItem.HECHO);
        return new TotalesResponse(backlog + enProgreso + bloqueados, enProgreso, bloqueados, vencidos);
    }

    private List<ItemResumenResponse> proximos() {
        ItemFiltro filtro = new ItemFiltro(null, null,
                Set.of(EstadoItem.BACKLOG, EstadoItem.EN_PROGRESO, EstadoItem.BLOQUEADO),
                null, null, null, null, null, false, OrdenItems.COMPROMISO);
        return itemService.buscar(filtro, PageRequest.of(0, LIMITE_LISTAS)).contenido().stream()
                .filter(item -> item.fechaCompromiso() != null)
                .toList();
    }

    private List<ItemResumenResponse> bloqueados() {
        ItemFiltro filtro = new ItemFiltro(null, null, Set.of(EstadoItem.BLOQUEADO), null, null, null, null, null,
                false, OrdenItems.ACTUALIZADO);
        return itemService.buscar(filtro, PageRequest.of(0, LIMITE_LISTAS)).contenido();
    }

    private static EspacioResumenResponse resumen(EspacioResponse espacio, long proyectos,
            Map<EstadoItem, Long> conteos) {
        return new EspacioResumenResponse(espacio.id(), espacio.nombre(), espacio.color(), proyectos,
                conteos.getOrDefault(EstadoItem.BACKLOG, 0L),
                conteos.getOrDefault(EstadoItem.EN_PROGRESO, 0L),
                conteos.getOrDefault(EstadoItem.BLOQUEADO, 0L),
                conteos.getOrDefault(EstadoItem.HECHO, 0L));
    }
}
