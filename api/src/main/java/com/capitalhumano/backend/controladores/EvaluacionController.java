package com.capitalhumano.backend.controladores;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.capitalhumano.backend.dto.CandidatoCuestionarioDTO;
import com.capitalhumano.backend.dto.EvaluacionDTO;
import com.capitalhumano.backend.dto.SolicitudEvaluacionDTO;
import com.capitalhumano.backend.gestores.GestorEvaluaciones;

import jakarta.validation.Valid;

/** CU25 - Evaluar candidatos. */
@RestController
@RequestMapping("/api/evaluaciones")
public class EvaluacionController {

    private final GestorEvaluaciones gestor;

    public EvaluacionController(GestorEvaluaciones gestor) {
        this.gestor = gestor;
    }

    @PostMapping
    public ResponseEntity<List<CandidatoCuestionarioDTO>> generar(@Valid @RequestBody SolicitudEvaluacionDTO dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(gestor.generarEvaluaciones(
                dto.getNrosCandidatos(), dto.getCodigoPuesto(), dto.getIdUsuarioConsultor()));
    }

    @GetMapping
    public ResponseEntity<List<EvaluacionDTO>> buscarPorPuesto(@RequestParam String codigoPuesto) {
        return ResponseEntity.ok(gestor.buscarEvaluacionesPorPuesto(codigoPuesto));
    }
}
