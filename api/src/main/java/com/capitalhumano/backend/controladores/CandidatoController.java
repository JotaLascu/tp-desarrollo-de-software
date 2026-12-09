package com.capitalhumano.backend.controladores;

import java.io.IOException;
import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.capitalhumano.backend.dto.CandidatoGestionDTO;
import com.capitalhumano.backend.dto.ResultadoImportacionDTO;
import com.capitalhumano.backend.excepciones.ReglaNegocioException;
import com.capitalhumano.backend.gestores.GestorCandidatos;

/** CU06 - Candidatos. */
@RestController
@RequestMapping("/api/candidatos")
public class CandidatoController {

    private final GestorCandidatos gestor;

    public CandidatoController(GestorCandidatos gestor) {
        this.gestor = gestor;
    }

    @PostMapping("/importar")
    public ResponseEntity<ResultadoImportacionDTO> importarCSV(@RequestParam("archivo") MultipartFile archivo) {
        if (archivo == null || archivo.isEmpty()) {
            throw new ReglaNegocioException("Debe seleccionar un archivo CSV.");
        }
        try {
            return ResponseEntity.ok(gestor.importarCandidatos(archivo.getInputStream()));
        } catch (IOException e) {
            throw new ReglaNegocioException("No se pudo leer el archivo seleccionado.");
        }
    }

    @GetMapping
    public ResponseEntity<List<CandidatoGestionDTO>> buscar(@RequestParam(required = false) String apellido,
            @RequestParam(required = false) String nombre, @RequestParam(required = false) String nroCandidato) {
        return ResponseEntity.ok(gestor.buscarCandidatos(apellido, nombre, nroCandidato));
    }
}
