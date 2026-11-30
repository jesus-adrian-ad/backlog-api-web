package com.yisoft.backlog.proyecto;

import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Endpoints de proyectos: anidados bajo su espacio para listar y crear, y directos por id para el resto.
 */
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class ProyectoController {

    private final ProyectoService proyectoService;

    @GetMapping("/espacios/{espacioId}/proyectos")
    public List<ProyectoResponse> listar(@PathVariable Long espacioId,
            @RequestParam(defaultValue = "false") boolean incluirArchivados) {
        return proyectoService.listar(espacioId, incluirArchivados);
    }

    @PostMapping("/espacios/{espacioId}/proyectos")
    @ResponseStatus(HttpStatus.CREATED)
    public ProyectoResponse crear(@PathVariable Long espacioId, @Valid @RequestBody ProyectoRequest solicitud) {
        return proyectoService.crear(espacioId, solicitud);
    }

    @GetMapping("/proyectos/{id}")
    public ProyectoResponse consultar(@PathVariable Long id) {
        return proyectoService.consultar(id);
    }

    @PutMapping("/proyectos/{id}")
    public ProyectoResponse actualizar(@PathVariable Long id, @Valid @RequestBody ProyectoUpdateRequest solicitud) {
        return proyectoService.actualizar(id, solicitud);
    }

    @DeleteMapping("/proyectos/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void archivar(@PathVariable Long id) {
        proyectoService.archivar(id);
    }

    @PostMapping("/proyectos/{id}/restaurar")
    public ProyectoResponse restaurar(@PathVariable Long id) {
        return proyectoService.restaurar(id);
    }
}
