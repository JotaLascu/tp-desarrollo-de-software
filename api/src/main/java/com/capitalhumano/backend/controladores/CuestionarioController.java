package com.capitalhumano.backend.controladores;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.capitalhumano.backend.dto.CandidatoCuestionarioDTO;
import com.capitalhumano.backend.dto.ClaveAccesoDTO;
import com.capitalhumano.backend.dto.PreguntaBloqueDTO;
import com.capitalhumano.backend.dto.RespuestaDTO;
import com.capitalhumano.backend.dto.ResultadoDTO;
import com.capitalhumano.backend.gestores.GestorCuestionario;

import jakarta.validation.Valid;

/** CU26 - Completar cuestionario. */
@RestController
@RequestMapping("/api/cuestionarios")
public class CuestionarioController {

    private final GestorCuestionario gestor;

    public CuestionarioController(GestorCuestionario gestor) {
        this.gestor = gestor;
    }

    @PostMapping("/iniciar")
    public ResponseEntity<CandidatoCuestionarioDTO> iniciar(@Valid @RequestBody ClaveAccesoDTO dto) {
        return ResponseEntity.ok(gestor.iniciarCuestionario(dto.getClaveAcceso()));
    }

    @GetMapping("/{idCuestionario}/bloque-actual")
    public ResponseEntity<List<PreguntaBloqueDTO>> obtenerBloqueActual(@PathVariable Long idCuestionario) {
        return ResponseEntity.ok(gestor.obtenerBloqueActual(idCuestionario));
    }

    @PostMapping("/respuestas")
    public ResponseEntity<Void> responder(@RequestBody RespuestaDTO dto) {
        gestor.guardarRespuesta(dto);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{idCuestionario}/avanzar")
    public ResponseEntity<Boolean> avanzarBloque(@PathVariable Long idCuestionario) {
        return ResponseEntity.ok(gestor.avanzarBloque(idCuestionario));
    }

    @PostMapping("/{idCuestionario}/finalizar")
    public ResponseEntity<ResultadoDTO> finalizar(@PathVariable Long idCuestionario) {
        return ResponseEntity.ok(gestor.finalizarCuestionario(idCuestionario));
    }
}
