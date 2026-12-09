package com.capitalhumano.backend.controladores;

import java.util.List;

import org.springframework.http.HttpStatus;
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

import com.capitalhumano.backend.dto.GeneracionIADTO;
import com.capitalhumano.backend.dto.PreguntaDTO;
import com.capitalhumano.backend.gestores.GestorPreguntas;

/** CU20, CU21, CU22, CU23 y CU33 - Preguntas. */
@RestController
@RequestMapping("/api/preguntas")
public class PreguntaController {

    private final GestorPreguntas gestor;

    public PreguntaController(GestorPreguntas gestor) {
        this.gestor = gestor;
    }

    @GetMapping
    public ResponseEntity<List<PreguntaDTO>> buscar(@RequestParam(required = false) String competencia,
            @RequestParam(required = false) String factor, @RequestParam(required = false) String nombre) {
        return ResponseEntity.ok(gestor.buscarPreguntas(competencia, factor, nombre));
    }

    @PostMapping
    public ResponseEntity<PreguntaDTO> crear(@RequestBody PreguntaDTO dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(gestor.agregarPregunta(dto));
    }

    @PutMapping("/{idPregunta}")
    public ResponseEntity<PreguntaDTO> modificar(@PathVariable Long idPregunta, @RequestBody PreguntaDTO dto) {
        dto.setIdPregunta(idPregunta);
        return ResponseEntity.ok(gestor.modificarPregunta(dto));
    }

    @DeleteMapping("/{idPregunta}")
    public ResponseEntity<Void> eliminar(@PathVariable Long idPregunta, @RequestParam String idUsuario) {
        gestor.eliminarPregunta(idPregunta, idUsuario);
        return ResponseEntity.noContent().build();
    }

    /** CU33 (opcional). */
    @PostMapping("/generar-ia")
    public ResponseEntity<PreguntaDTO> generarConIA(@RequestBody GeneracionIADTO dto) {
        return ResponseEntity.ok(gestor.generarPreguntaConIA(dto.getCompetencia(), dto.getFactor(),
                dto.getDescripcion(), dto.getOpciones()));
    }
}
