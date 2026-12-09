package com.yisoft.backlog.item;

import com.yisoft.backlog.common.web.PaginaResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.time.LocalDate;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Endpoints de ítems: búsqueda global o por proyecto, alta, edición, archivado, cambio de estado, avance y checklist.
 */
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class ItemController {

    private final ItemService itemService;

    @GetMapping("/items")
    public PaginaResponse<ItemResumenResponse> buscar(
            @RequestParam(required = false) Long espacioId,
            @RequestParam(required = false) Long proyectoId,
            @RequestParam(required = false) Set<EstadoItem> estado,
            @RequestParam(required = false) PrioridadItem prioridad,
            @RequestParam(required = false) TipoItem tipo,
            @RequestParam(required = false) Long etiquetaId,
            @RequestParam(required = false) String q,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hechoDesde,
            @RequestParam(defaultValue = "false") boolean incluirArchivados,
            @RequestParam(defaultValue = "COMPROMISO") OrdenItems orden,
            @RequestParam(defaultValue = "0") @Min(0) int pagina,
            @RequestParam(defaultValue = "50") @Min(1) @Max(500) int tamano) {
        ItemFiltro filtro = new ItemFiltro(espacioId, proyectoId, estado, prioridad, tipo, etiquetaId, q,
                hechoDesde, incluirArchivados, orden);
        return itemService.buscar(filtro, PageRequest.of(pagina, tamano));
    }

    @PostMapping("/proyectos/{proyectoId}/items")
    @ResponseStatus(HttpStatus.CREATED)
    public ItemResponse crear(@PathVariable Long proyectoId, @Valid @RequestBody ItemRequest solicitud) {
        return itemService.crear(proyectoId, solicitud);
    }

    @GetMapping("/items/{id}")
    public ItemResponse consultar(@PathVariable Long id) {
        return itemService.consultar(id);
    }

    @PutMapping("/items/{id}")
    public ItemResponse actualizar(@PathVariable Long id, @Valid @RequestBody ItemUpdateRequest solicitud) {
        return itemService.actualizar(id, solicitud);
    }

    @PatchMapping("/items/{id}/estado")
    public ItemResponse cambiarEstado(@PathVariable Long id, @Valid @RequestBody CambioEstadoRequest solicitud) {
        return itemService.cambiarEstado(id, solicitud);
    }

    @PutMapping("/items/{id}/avance")
    public ItemResponse ajustarAvance(@PathVariable Long id, @Valid @RequestBody AvanceRequest solicitud) {
        return itemService.ajustarAvance(id, solicitud);
    }

    @DeleteMapping("/items/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void archivar(@PathVariable Long id) {
        itemService.archivar(id);
    }

    @PostMapping("/items/{id}/restaurar")
    public ItemResponse restaurar(@PathVariable Long id) {
        return itemService.restaurar(id);
    }

    @PostMapping("/items/{id}/checklist")
    @ResponseStatus(HttpStatus.CREATED)
    public ChecklistItemResponse agregarAlChecklist(@PathVariable Long id,
            @Valid @RequestBody ChecklistRequest solicitud) {
        return itemService.agregarAlChecklist(id, solicitud);
    }

    @PatchMapping("/items/{id}/checklist/{puntoId}")
    public ChecklistItemResponse editarChecklist(@PathVariable Long id, @PathVariable Long puntoId,
            @Valid @RequestBody ChecklistUpdateRequest solicitud) {
        return itemService.editarChecklist(id, puntoId, solicitud);
    }

    @DeleteMapping("/items/{id}/checklist/{puntoId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void quitarDelChecklist(@PathVariable Long id, @PathVariable Long puntoId) {
        itemService.quitarDelChecklist(id, puntoId);
    }
}
