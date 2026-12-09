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

import com.capitalhumano.backend.dto.CompetenciaDTO;
import com.capitalhumano.backend.gestores.GestorCompetencias;

/** CU13 - Competencias. */
@RestController
@RequestMapping("/api/competencias")
public class CompetenciaController {

    private final GestorCompetencias gestor;

    public CompetenciaController(GestorCompetencias gestor) {
        this.gestor = gestor;
    }

    @PostMapping
    public ResponseEntity<CompetenciaDTO> crear(@RequestBody CompetenciaDTO dto) {
        CompetenciaDTO creada = gestor.darAltaCompetencia(dto);
        return ResponseEntity.created(URI.create("/api/competencias/" + creada.getCodigo())).body(creada);
    }

    @PutMapping("/{codigo}")
    public ResponseEntity<CompetenciaDTO> modificar(@PathVariable String codigo, @RequestBody CompetenciaDTO dto) {
        return ResponseEntity.ok(gestor.modificarCompetencia(codigo, dto));
    }

    @DeleteMapping("/{codigo}")
    public ResponseEntity<Void> darBaja(@PathVariable String codigo, @RequestParam String idUsuario) {
        gestor.darBajaCompetencia(codigo, idUsuario);
        return ResponseEntity.noContent().build();
    }

    @GetMapping
    public ResponseEntity<List<CompetenciaDTO>> buscar(@RequestParam(required = false) String nombre) {
        return ResponseEntity.ok(gestor.buscarCompetencias(nombre));
    }
}
