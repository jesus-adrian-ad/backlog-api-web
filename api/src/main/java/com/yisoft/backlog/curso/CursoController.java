package com.yisoft.backlog.curso;

import jakarta.validation.Valid;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/**
 * Endpoints del catálogo de cursos: importar paquete .zip, listar, consultar, meta, previos, eliminar y exportar.
 */
@RestController
@RequestMapping("/api/v1/cursos")
@RequiredArgsConstructor
public class CursoController {

    private final CursoService cursoService;

    @PostMapping(path = "/importar", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public ImportacionResponse importar(@RequestPart("archivo") MultipartFile archivo) {
        try {
            return cursoService.importar(archivo.getBytes());
        } catch (IOException excepcion) {
            throw new UncheckedIOException("No se pudo leer el archivo recibido", excepcion);
        }
    }

    @GetMapping
    public List<CursoResumenResponse> listar() {
        return cursoService.listar();
    }

    @GetMapping("/{id}")
    public CursoResponse consultar(@PathVariable Long id) {
        return cursoService.consultar(id);
    }

    @PutMapping("/{id}/meta")
    public CursoResponse definirMeta(@PathVariable Long id, @RequestBody MetaRequest solicitud) {
        return cursoService.definirMeta(id, solicitud);
    }

    @PutMapping("/{id}/previos")
    public CursoResponse definirPrevios(@PathVariable Long id, @Valid @RequestBody PreviosRequest solicitud) {
        return cursoService.definirPrevios(id, solicitud);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminar(@PathVariable Long id) {
        cursoService.eliminar(id);
    }

    @GetMapping("/{id}/exportar")
    public ResponseEntity<byte[]> exportar(@PathVariable Long id) {
        return cursoService.exportar(id).comoRespuesta();
    }
}
