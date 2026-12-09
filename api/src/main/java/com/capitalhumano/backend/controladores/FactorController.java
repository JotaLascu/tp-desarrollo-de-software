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

import com.capitalhumano.backend.dto.FactorDTO;
import com.capitalhumano.backend.gestores.GestorFactores;

/** CU17 - Factores. */
@RestController
@RequestMapping("/api/factores")
public class FactorController {

    private final GestorFactores gestor;

    public FactorController(GestorFactores gestor) {
        this.gestor = gestor;
    }

    @PostMapping
    public ResponseEntity<FactorDTO> crear(@RequestBody FactorDTO dto) {
        FactorDTO creado = gestor.darAltaFactor(dto);
        return ResponseEntity.created(URI.create("/api/factores/" + creado.getCodigo())).body(creado);
    }

    @PutMapping("/{codigo}")
    public ResponseEntity<FactorDTO> modificar(@PathVariable String codigo, @RequestBody FactorDTO dto) {
        return ResponseEntity.ok(gestor.modificarFactor(codigo, dto));
    }

    @DeleteMapping("/{codigo}")
    public ResponseEntity<Void> darBaja(@PathVariable String codigo, @RequestParam String idUsuario) {
        gestor.darBajaFactor(codigo, idUsuario);
        return ResponseEntity.noContent().build();
    }

    @GetMapping
    public ResponseEntity<List<FactorDTO>> buscar(@RequestParam(required = false) String competencia,
            @RequestParam(required = false) String nombre) {
        return ResponseEntity.ok(gestor.buscarFactores(competencia, nombre));
    }
}
