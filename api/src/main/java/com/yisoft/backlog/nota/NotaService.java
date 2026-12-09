package com.yisoft.backlog.nota;

import com.yisoft.backlog.common.error.RecursoNoEncontradoException;
import com.yisoft.backlog.common.error.RegistroInvalidoException;
import com.yisoft.backlog.common.web.ArchivoDescarga;
import com.yisoft.backlog.common.web.PaginaResponse;
import com.yisoft.backlog.curso.Leccion;
import com.yisoft.backlog.curso.LeccionService;
import com.yisoft.backlog.item.Item;
import com.yisoft.backlog.item.ItemService;
import com.yisoft.backlog.proyecto.Proyecto;
import com.yisoft.backlog.proyecto.ProyectoService;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Casos de uso de notas: búsqueda por carpeta (con subcarpetas), texto, fijadas o vínculo; alta y guardado
 * completo con vínculo a proyecto, ítem o lección; fijar; eliminar; exportar a .md o .zip e importar archivos .md.
 */
@Service
@RequiredArgsConstructor
public class NotaService {

    static final int MAXIMO_ARCHIVOS = 20;
    static final int MAXIMO_BYTES = 1_048_576;
    private static final Sort ORDEN = Sort.by(Sort.Order.desc("fijada"), Sort.Order.desc("actualizadoEn"),
            Sort.Order.desc("id"));
    private static final char BOM = '﻿';

    private final NotaRepository notaRepository;
    private final CarpetaService carpetaService;
    private final ProyectoService proyectoService;
    private final ItemService itemService;
    private final LeccionService leccionService;
    private final NotaMapper notaMapper;
    private final ExportadorNotas exportador;

    @Transactional(readOnly = true)
    public PaginaResponse<NotaResumenResponse> buscar(NotaFiltro filtro, int pagina, int tamano) {
        Set<Long> carpetas = carpetasDelFiltro(filtro);
        Page<Nota> resultado = notaRepository.findAll(NotaEspecificaciones.de(filtro, carpetas),
                PageRequest.of(pagina, tamano, ORDEN));
        return PaginaResponse.de(resultado, notaMapper::aResumenes);
    }

    @Transactional(readOnly = true)
    public NotaResponse consultar(Long id) {
        return notaMapper.aResponse(obtener(id));
    }

    @Transactional
    public NotaResponse crear(NotaRequest solicitud) {
        Nota nota = new Nota(carpeta(solicitud.carpetaId()), solicitud.titulo().strip(), solicitud.contenido());
        vincular(nota, solicitud);
        return notaMapper.aResponse(notaRepository.save(nota));
    }

    @Transactional
    public NotaResponse actualizar(Long id, NotaRequest solicitud) {
        Nota nota = obtener(id);
        nota.actualizar(carpeta(solicitud.carpetaId()), solicitud.titulo().strip(), solicitud.contenido());
        vincular(nota, solicitud);
        notaRepository.flush();
        return notaMapper.aResponse(nota);
    }

    @Transactional
    public NotaResponse fijar(Long id, boolean fijada) {
        Nota nota = obtener(id);
        nota.fijar(fijada);
        return notaMapper.aResponse(nota);
    }

    @Transactional
    public void eliminar(Long id) {
        notaRepository.delete(obtener(id));
    }

    @Transactional(readOnly = true)
    public ArchivoDescarga exportar(Long id) {
        return exportador.markdown(obtener(id));
    }

    @Transactional(readOnly = true)
    public ArchivoDescarga exportarZip(Long carpetaId) {
        ArbolCarpetas arbol = carpetaService.arbol();
        if (carpetaId == null) {
            return exportador.zip("notas", notaRepository.findAllByOrderByTituloAsc(), arbol, null);
        }
        Carpeta carpeta = carpetaService.obtener(carpetaId);
        List<Nota> notas = notaRepository.findAllByCarpeta_IdInOrderByTituloAsc(arbol.subarbol(carpetaId));
        return exportador.zip(carpeta.getNombre(), notas, arbol, carpetaId);
    }

    @Transactional
    public List<NotaResumenResponse> importar(Long carpetaId, List<ArchivoMarkdown> archivos) {
        if (archivos.isEmpty() || archivos.size() > MAXIMO_ARCHIVOS) {
            throw new RegistroInvalidoException("Importa entre 1 y " + MAXIMO_ARCHIVOS + " archivos a la vez");
        }
        Carpeta carpeta = carpeta(carpetaId);
        List<Nota> notas = archivos.stream()
                .map(archivo -> {
                    String contenido = leerMarkdown(archivo);
                    return new Nota(carpeta, NotaMarkdown.tituloDeImportacion(contenido, archivo.nombre()), contenido);
                })
                .toList();
        return notaMapper.aResumenes(notaRepository.saveAll(notas));
    }

    private Set<Long> carpetasDelFiltro(NotaFiltro filtro) {
        if (filtro.carpetaId() == null) {
            return null;
        }
        carpetaService.obtener(filtro.carpetaId());
        return filtro.incluirSubcarpetas() ? carpetaService.arbol().subarbol(filtro.carpetaId()) : Set.of(filtro.carpetaId());
    }

    private void vincular(Nota nota, NotaRequest solicitud) {
        if (Stream.of(solicitud.proyectoId(), solicitud.itemId(), solicitud.leccionId()).filter(Objects::nonNull).count() > 1) {
            throw new RegistroInvalidoException("Una nota se vincula a un solo destino: proyecto, ítem o lección");
        }
        Proyecto proyecto = solicitud.proyectoId() == null ? null : proyectoService.obtener(solicitud.proyectoId());
        Item item = solicitud.itemId() == null ? null : itemService.obtener(solicitud.itemId());
        Leccion leccion = solicitud.leccionId() == null ? null : leccionService.obtener(solicitud.leccionId());
        nota.vincular(proyecto, item, leccion);
    }

    private Carpeta carpeta(Long carpetaId) {
        return carpetaId == null ? null : carpetaService.obtener(carpetaId);
    }

    private Nota obtener(Long id) {
        return notaRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe la nota " + id));
    }

    private static String leerMarkdown(ArchivoMarkdown archivo) {
        if (!NotaMarkdown.esExtensionPermitida(archivo.nombre())) {
            throw new RegistroInvalidoException("Solo se importan archivos .md, .markdown o .txt: " + archivo.nombre());
        }
        if (archivo.contenido().length > MAXIMO_BYTES) {
            throw new RegistroInvalidoException("El archivo " + archivo.nombre() + " pesa más de 1 MB");
        }
        try {
            String texto = StandardCharsets.UTF_8.newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                    .decode(ByteBuffer.wrap(archivo.contenido()))
                    .toString();
            return texto.indexOf(BOM) == 0 ? texto.substring(1) : texto;
        } catch (CharacterCodingException excepcion) {
            throw new RegistroInvalidoException("El archivo " + archivo.nombre() + " no está en UTF-8");
        }
    }
}
