package com.yisoft.backlog.nota;

import com.yisoft.backlog.common.web.PaginaResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.nio.charset.StandardCharsets;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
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
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/**
 * Endpoints de notas: búsqueda, alta, guardado, fijar, eliminación, exportación (.md y .zip) e importación de .md.
 */
@RestController
@RequestMapping("/api/v1/notas")
@RequiredArgsConstructor
public class NotaController {

    private final NotaService notaService;

    @GetMapping
    public PaginaResponse<NotaResumenResponse> buscar(
            @RequestParam(required = false) Long carpetaId,
            @RequestParam(defaultValue = "true") boolean incluirSubcarpetas,
            @RequestParam(defaultValue = "false") boolean fijadas,
            @RequestParam(required = false) String q,
            @RequestParam(required = false) Long proyectoId,
            @RequestParam(required = false) Long itemId,
            @RequestParam(defaultValue = "0") @Min(0) int pagina,
            @RequestParam(defaultValue = "100") @Min(1) @Max(500) int tamano) {
        NotaFiltro filtro = new NotaFiltro(carpetaId, incluirSubcarpetas, fijadas, q, proyectoId, itemId);
        return notaService.buscar(filtro, pagina, tamano);
    }

    @GetMapping("/{id}")
    public NotaResponse consultar(@PathVariable Long id) {
        return notaService.consultar(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public NotaResponse crear(@Valid @RequestBody NotaRequest solicitud) {
        return notaService.crear(solicitud);
    }

    @PutMapping("/{id}")
    public NotaResponse actualizar(@PathVariable Long id, @Valid @RequestBody NotaRequest solicitud) {
        return notaService.actualizar(id, solicitud);
    }

    @PatchMapping("/{id}/fijada")
    public NotaResponse fijar(@PathVariable Long id, @Valid @RequestBody NotaFijadaRequest solicitud) {
        return notaService.fijar(id, solicitud.fijada());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminar(@PathVariable Long id) {
        notaService.eliminar(id);
    }

    @GetMapping("/{id}/exportar")
    public ResponseEntity<byte[]> exportar(@PathVariable Long id) {
        return descarga(notaService.exportar(id));
    }

    @GetMapping("/exportar")
    public ResponseEntity<byte[]> exportarZip(@RequestParam(required = false) Long carpetaId) {
        return descarga(notaService.exportarZip(carpetaId));
    }

    @PostMapping(path = "/importar", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public List<NotaResumenResponse> importar(@RequestParam(required = false) Long carpetaId,
            @RequestPart("archivos") List<MultipartFile> archivos) {
        return notaService.importar(carpetaId, archivos.stream().map(ArchivoMarkdown::de).toList());
    }

    private static ResponseEntity<byte[]> descarga(ArchivoDescarga archivo) {
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(archivo.nombre(), StandardCharsets.UTF_8).build().toString())
                .contentType(MediaType.parseMediaType(archivo.tipoContenido()))
                .body(archivo.contenido());
    }
}
