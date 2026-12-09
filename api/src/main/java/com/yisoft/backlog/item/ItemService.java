package com.yisoft.backlog.item;

import com.yisoft.backlog.comentario.Comentario;
import com.yisoft.backlog.comentario.ComentarioRepository;
import com.yisoft.backlog.comentario.TipoComentario;
import com.yisoft.backlog.common.error.RecursoNoEncontradoException;
import com.yisoft.backlog.common.web.PaginaResponse;
import com.yisoft.backlog.etiqueta.EtiquetaService;
import com.yisoft.backlog.proyecto.Proyecto;
import com.yisoft.backlog.proyecto.ProyectoService;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Casos de uso de ítems: búsqueda con filtros, alta y edición en proyectos activos, archivado,
 * checklist, ajuste de avance y cambios de estado, que quedan registrados en la bitácora con su justificación.
 */
@Service
@RequiredArgsConstructor
public class ItemService {

    private final ItemRepository itemRepository;
    private final ComentarioRepository comentarioRepository;
    private final ProyectoService proyectoService;
    private final EtiquetaService etiquetaService;
    private final ItemMapper itemMapper;
    private final Clock clock;

    @Transactional(readOnly = true)
    public PaginaResponse<ItemResumenResponse> buscar(ItemFiltro filtro, Pageable paginacion) {
        Page<Item> pagina = itemRepository.findAll(ItemEspecificaciones.de(filtro, clock.getZone()), paginacion);
        return PaginaResponse.de(pagina, this::aResumenes);
    }

    @Transactional(readOnly = true)
    public List<ItemResumenResponse> aResumenes(List<Item> items) {
        if (items.isEmpty()) {
            return List.of();
        }
        Map<Long, Comentario> ultimosCambios = comentarioRepository
                .findUltimosPorTipo(items.stream().map(Item::getId).toList(), TipoComentario.CAMBIO_ESTADO)
                .stream()
                .collect(Collectors.toMap(c -> c.getItem().getId(), Function.identity()));
        LocalDate hoy = LocalDate.now(clock);
        return items.stream()
                .map(item -> itemMapper.aResumen(item, motivoEstado(item, ultimosCambios.get(item.getId())), hoy))
                .toList();
    }

    @Transactional(readOnly = true)
    public ItemResponse consultar(Long id) {
        return aResponse(obtener(id));
    }

    @Transactional
    public ItemResponse crear(Long proyectoId, ItemRequest solicitud) {
        Proyecto proyecto = proyectoService.obtenerActivo(proyectoId);
        DatosItem datos = new DatosItem(solicitud.titulo().strip(), normalizar(solicitud.descripcion()),
                solicitud.tipo(), solicitud.prioridad(), solicitud.estimacionHoras(), solicitud.fechaCompromiso());
        Item item = new Item(proyecto, datos, etiquetaService.obtenerTodas(solicitud.etiquetaIds()));
        return aResponse(itemRepository.save(item));
    }

    @Transactional
    public ItemResponse actualizar(Long id, ItemUpdateRequest solicitud) {
        Item item = obtener(id);
        Proyecto proyecto = Objects.equals(item.getProyecto().getId(), solicitud.proyectoId())
                ? item.getProyecto()
                : proyectoService.obtenerActivo(solicitud.proyectoId());
        DatosItem datos = new DatosItem(solicitud.titulo().strip(), normalizar(solicitud.descripcion()),
                solicitud.tipo(), solicitud.prioridad(), solicitud.estimacionHoras(), solicitud.fechaCompromiso());
        item.actualizar(proyecto, datos, etiquetaService.obtenerTodas(solicitud.etiquetaIds()));
        return aResponse(item);
    }

    @Transactional
    public ItemResponse cambiarEstado(Long id, CambioEstadoRequest solicitud) {
        Item item = obtener(id);
        String justificacion = normalizar(solicitud.justificacion());
        EstadoItem anterior = item.cambiarEstado(solicitud.estado(), justificacion, clock.instant());
        comentarioRepository.save(Comentario.cambioDeEstado(item, anterior, solicitud.estado(), justificacion));
        return aResponse(item);
    }

    @Transactional
    public ItemResponse ajustarAvance(Long id, AvanceRequest solicitud) {
        Item item = obtener(id);
        item.ajustarAvance(solicitud.manual());
        return aResponse(item);
    }

    @Transactional
    public void archivar(Long id) {
        obtener(id).archivar();
    }

    @Transactional
    public ItemResponse restaurar(Long id) {
        Item item = obtener(id);
        item.restaurar();
        return aResponse(item);
    }

    @Transactional
    public ChecklistItemResponse agregarAlChecklist(Long itemId, ChecklistRequest solicitud) {
        ChecklistItem punto = obtener(itemId).agregarAlChecklist(solicitud.texto().strip());
        itemRepository.flush();
        return itemMapper.aResponse(punto);
    }

    @Transactional
    public ChecklistItemResponse editarChecklist(Long itemId, Long puntoId, ChecklistUpdateRequest solicitud) {
        String texto = solicitud.texto() == null ? null : solicitud.texto().strip();
        return itemMapper.aResponse(obtener(itemId).editarChecklist(puntoId, texto, solicitud.hecho()));
    }

    @Transactional
    public void quitarDelChecklist(Long itemId, Long puntoId) {
        obtener(itemId).quitarDelChecklist(puntoId);
    }

    @Transactional(readOnly = true)
    public Item obtener(Long id) {
        return itemRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el ítem " + id));
    }

    private ItemResponse aResponse(Item item) {
        return itemMapper.aResponse(item, LocalDate.now(clock));
    }

    private static String motivoEstado(Item item, Comentario ultimoCambio) {
        if (ultimoCambio == null || ultimoCambio.getEstadoNuevo() != item.getEstado()) {
            return null;
        }
        return ultimoCambio.getTexto();
    }

    private static String normalizar(String texto) {
        return texto == null || texto.isBlank() ? null : texto.strip();
    }
}
