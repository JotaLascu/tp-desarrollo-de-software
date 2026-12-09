package com.capitalhumano.backend.controladores;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.capitalhumano.backend.dto.CredencialesCandidatoDTO;
import com.capitalhumano.backend.dto.CredencialesDTO;
import com.capitalhumano.backend.dto.SesionDTO;
import com.capitalhumano.backend.gestores.GestorAutenticacion;

import jakarta.validation.Valid;

/** CU01 - Autenticar usuario. */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final GestorAutenticacion gestor;

    public AuthController(GestorAutenticacion gestor) {
        this.gestor = gestor;
    }

    @PostMapping("/consultor")
    public ResponseEntity<SesionDTO> loginConsultor(@Valid @RequestBody CredencialesDTO dto) {
        return ResponseEntity.ok(gestor.autenticarConsultor(dto));
    }

    @PostMapping("/candidato")
    public ResponseEntity<SesionDTO> loginCandidato(@Valid @RequestBody CredencialesCandidatoDTO dto) {
        return ResponseEntity.ok(gestor.autenticarCandidato(dto));
    }
}
