package com.yisoft.backlog.comentario;

import com.yisoft.backlog.item.Item;
import com.yisoft.backlog.item.ItemService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Consulta de la bitácora de un ítem y alta de comentarios y stoppers.
 * Los cambios de estado los registra {@link ItemService} al aplicarlos.
 */
@Service
@RequiredArgsConstructor
public class ComentarioService {

    private final ComentarioRepository comentarioRepository;
    private final ComentarioMapper comentarioMapper;
    private final ItemService itemService;

    @Transactional(readOnly = true)
    public List<ComentarioResponse> listar(Long itemId) {
        itemService.obtener(itemId);
        return comentarioMapper.aResponses(comentarioRepository.findAllByItemIdOrderByIdDesc(itemId));
    }

    @Transactional
    public ComentarioResponse comentar(Long itemId, ComentarioRequest solicitud) {
        Item item = itemService.obtener(itemId);
        Comentario comentario = Comentario.nota(item, solicitud.esStopper(), solicitud.texto().strip());
        return comentarioMapper.aResponse(comentarioRepository.save(comentario));
    }
}
