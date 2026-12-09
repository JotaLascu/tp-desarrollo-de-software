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

import com.capitalhumano.backend.dto.FiltroPuestoDTO;
import com.capitalhumano.backend.dto.PuestoDTO;
import com.capitalhumano.backend.gestores.GestorPuestos;

/** CU09 - Puestos. */
@RestController
@RequestMapping("/api/puestos")
public class PuestoController {

    private final GestorPuestos gestor;

    public PuestoController(GestorPuestos gestor) {
        this.gestor = gestor;
    }

    @PostMapping
    public ResponseEntity<PuestoDTO> crear(@RequestBody PuestoDTO dto) {
        PuestoDTO creado = gestor.crearPuesto(dto);
        return ResponseEntity.created(URI.create("/api/puestos/" + creado.getCodigo())).body(creado);
    }

    @PutMapping("/{codigo}")
    public ResponseEntity<PuestoDTO> actualizar(@PathVariable String codigo, @RequestBody PuestoDTO dto) {
        return ResponseEntity.ok(gestor.actualizarPuesto(codigo, dto));
    }

    @DeleteMapping("/{codigo}")
    public ResponseEntity<Void> darBaja(@PathVariable String codigo, @RequestParam String idUsuario) {
        gestor.darBajaPuesto(codigo, idUsuario);
        return ResponseEntity.noContent().build();
    }

    @GetMapping
    public ResponseEntity<List<PuestoDTO>> buscar(FiltroPuestoDTO filtro) {
        return ResponseEntity.ok(gestor.buscarPuestos(filtro));
    }

    @GetMapping("/empresas")
    public ResponseEntity<List<String>> empresas() {
        return ResponseEntity.ok(gestor.listarEmpresas());
    }

    @GetMapping("/{codigo}")
    public ResponseEntity<PuestoDTO> obtener(@PathVariable String codigo) {
        return ResponseEntity.ok(gestor.obtenerPuesto(codigo));
    }
}
