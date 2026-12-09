package com.yisoft.backlog.curso;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Endpoints de lecciones: consulta con repaso y marca de completada.
 */
@RestController
@RequestMapping("/api/v1/lecciones")
@RequiredArgsConstructor
public class LeccionController {

    private final LeccionService leccionService;

    @GetMapping("/{id}")
    public LeccionResponse consultar(@PathVariable Long id) {
        return leccionService.consultar(id);
    }

    @PutMapping("/{id}/completada")
    public LeccionResponse marcar(@PathVariable Long id, @Valid @RequestBody CompletadaRequest solicitud) {
        return leccionService.marcar(id, solicitud.completada());
    }
}
