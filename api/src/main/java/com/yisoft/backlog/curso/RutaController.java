package com.yisoft.backlog.curso;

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
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Endpoints de rutas de aprendizaje: listado, mapa, alta, edición, eliminación y cursos de la ruta.
 */
@RestController
@RequestMapping("/api/v1/rutas")
@RequiredArgsConstructor
public class RutaController {

    private final RutaService rutaService;

    @GetMapping
    public List<RutaResumenResponse> listar() {
        return rutaService.listar();
    }

    @GetMapping("/{id}")
    public RutaResponse consultar(@PathVariable Long id) {
        return rutaService.consultar(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public RutaResumenResponse crear(@Valid @RequestBody RutaRequest solicitud) {
        return rutaService.crear(solicitud);
    }

    @PutMapping("/{id}")
    public RutaResumenResponse actualizar(@PathVariable Long id, @Valid @RequestBody RutaRequest solicitud) {
        return rutaService.actualizar(id, solicitud);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminar(@PathVariable Long id) {
        rutaService.eliminar(id);
    }

    @PostMapping("/{id}/cursos")
    public RutaResponse agregarCurso(@PathVariable Long id, @Valid @RequestBody RutaCursoRequest solicitud) {
        return rutaService.agregarCurso(id, solicitud.cursoId());
    }

    @DeleteMapping("/{id}/cursos/{cursoId}")
    public RutaResponse quitarCurso(@PathVariable Long id, @PathVariable Long cursoId) {
        return rutaService.quitarCurso(id, cursoId);
    }
}
