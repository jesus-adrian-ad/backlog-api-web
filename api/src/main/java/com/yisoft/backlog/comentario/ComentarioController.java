package com.yisoft.backlog.comentario;

import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Endpoints de la bitácora de un ítem, del más reciente al más antiguo.
 */
@RestController
@RequestMapping("/api/v1/items/{itemId}/comentarios")
@RequiredArgsConstructor
public class ComentarioController {

    private final ComentarioService comentarioService;

    @GetMapping
    public List<ComentarioResponse> listar(@PathVariable Long itemId) {
        return comentarioService.listar(itemId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ComentarioResponse comentar(@PathVariable Long itemId, @Valid @RequestBody ComentarioRequest solicitud) {
        return comentarioService.comentar(itemId, solicitud);
    }
}
