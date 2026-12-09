package com.capitalhumano.backend.controladores;

import java.net.URI;
import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.capitalhumano.backend.dto.OpcionRespuestaDTO;
import com.capitalhumano.backend.gestores.GestorOpcionesRespuesta;

/** CU24 y CU29 - Opciones de respuesta. */
@RestController
@RequestMapping("/api/opciones-respuesta")
public class OpcionRespuestaController {

    private final GestorOpcionesRespuesta gestor;

    public OpcionRespuestaController(GestorOpcionesRespuesta gestor) {
        this.gestor = gestor;
    }

    @PostMapping
    public ResponseEntity<OpcionRespuestaDTO> crear(@RequestBody OpcionRespuestaDTO dto) {
        OpcionRespuestaDTO creada = gestor.crearOpcionRespuesta(dto);
        return ResponseEntity.created(URI.create("/api/opciones-respuesta/" + creada.getIdOpcionRespuesta())).body(creada);
    }

    @PutMapping("/{idOpcionRespuesta}")
    public ResponseEntity<OpcionRespuestaDTO> modificar(@PathVariable Long idOpcionRespuesta,
            @RequestBody OpcionRespuestaDTO dto) {
        return ResponseEntity.ok(gestor.modificarOpcionRespuesta(idOpcionRespuesta, dto));
    }

    @DeleteMapping("/{idOpcionRespuesta}")
    public ResponseEntity<Void> eliminar(@PathVariable Long idOpcionRespuesta, @RequestParam String idUsuario) {
        gestor.eliminarOpcionRespuesta(idOpcionRespuesta, idUsuario);
        return ResponseEntity.noContent().build();
    }

    @GetMapping
    public ResponseEntity<List<OpcionRespuestaDTO>> buscar(@RequestParam(required = false) String nombre) {
        return ResponseEntity.ok(gestor.buscarOpcionesRespuesta(nombre));
    }
}
