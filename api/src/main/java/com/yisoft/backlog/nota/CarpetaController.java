package com.yisoft.backlog.nota;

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
 * Endpoints de carpetas de notas: listado plano (el cliente arma el árbol), alta, edición y eliminación.
 */
@RestController
@RequestMapping("/api/v1/carpetas")
@RequiredArgsConstructor
public class CarpetaController {

    private final CarpetaService carpetaService;

    @GetMapping
    public List<CarpetaResponse> listar() {
        return carpetaService.listar();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CarpetaResponse crear(@Valid @RequestBody CarpetaRequest solicitud) {
        return carpetaService.crear(solicitud);
    }

    @PutMapping("/{id}")
    public CarpetaResponse actualizar(@PathVariable Long id, @Valid @RequestBody CarpetaRequest solicitud) {
        return carpetaService.actualizar(id, solicitud);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminar(@PathVariable Long id) {
        carpetaService.eliminar(id);
    }
}
