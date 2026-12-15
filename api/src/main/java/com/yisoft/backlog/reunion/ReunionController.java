package com.yisoft.backlog.reunion;

import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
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
 * Endpoints de reuniones: listado y búsqueda, alta desde plantilla, renombrado, eliminación, proyectos de la reunión y gestión de puntos.
 */
@RestController
@RequestMapping("/api/v1/reuniones")
@RequiredArgsConstructor
public class ReunionController {

    private final ReunionService reunionService;

    @GetMapping
    public List<ReunionResumenResponse> buscar(@RequestParam(required = false) TipoReunion tipo,
            @RequestParam(required = false) String q) {
        return reunionService.buscar(tipo, q);
    }

    @GetMapping("/{id}")
    public ReunionResponse consultar(@PathVariable Long id) {
        return reunionService.consultar(id);
    }

    @PostMapping
    public ResponseEntity<ReunionResponse> crear(@Valid @RequestBody ReunionRequest solicitud) {
        ReunionCreada creada = reunionService.crear(solicitud);
        return ResponseEntity.status(creada.nueva() ? HttpStatus.CREATED : HttpStatus.OK).body(creada.reunion());
    }

    @PutMapping("/{id}")
    public ReunionResponse actualizar(@PathVariable Long id, @Valid @RequestBody ReunionActualizarRequest solicitud) {
        return reunionService.actualizar(id, solicitud);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminar(@PathVariable Long id) {
        reunionService.eliminar(id);
    }

    @PostMapping("/{id}/proyectos")
    @ResponseStatus(HttpStatus.CREATED)
    public ReunionResponse agregarProyecto(@PathVariable Long id, @Valid @RequestBody ProyectoReunionRequest solicitud) {
        return reunionService.agregarProyecto(id, solicitud);
    }

    @DeleteMapping("/{id}/proyectos/{proyectoId}")
    public ReunionResponse quitarProyecto(@PathVariable Long id, @PathVariable Long proyectoId) {
        return reunionService.quitarProyecto(id, proyectoId);
    }

    @PostMapping("/{id}/traer-pendientes")
    public TraspasoResponse traerPendientes(@PathVariable Long id) {
        return reunionService.traerPendientes(id);
    }

    @PostMapping("/{id}/puntos")
    @ResponseStatus(HttpStatus.CREATED)
    public ReunionResponse agregarPunto(@PathVariable Long id, @Valid @RequestBody PuntoRequest solicitud) {
        return reunionService.agregarPunto(id, solicitud);
    }

    @PatchMapping("/{id}/puntos/{puntoId}")
    public ReunionResponse editarPunto(@PathVariable Long id, @PathVariable Long puntoId,
            @Valid @RequestBody PuntoActualizarRequest solicitud) {
        return reunionService.editarPunto(id, puntoId, solicitud);
    }

    @DeleteMapping("/{id}/puntos/{puntoId}")
    public ReunionResponse eliminarPunto(@PathVariable Long id, @PathVariable Long puntoId) {
        return reunionService.eliminarPunto(id, puntoId);
    }
}
