package com.capitalhumano.backend.controladores;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.capitalhumano.backend.dto.DocumentoDTO;
import com.capitalhumano.backend.dto.OrdenMeritoDTO;
import com.capitalhumano.backend.dto.ParametrosReporteDTO;
import com.capitalhumano.backend.gestores.GestorReportes;
import com.capitalhumano.backend.gestores.TipoReporte;

/** CU28 - Emitir orden de merito. */
@RestController
@RequestMapping("/api/reportes")
public class ReporteController {

    private final GestorReportes gestor;

    public ReporteController(GestorReportes gestor) {
        this.gestor = gestor;
    }

    /** Vista del orden de merito en pantalla. */
    @GetMapping("/orden-merito")
    public ResponseEntity<OrdenMeritoDTO> verOrdenMerito(@RequestParam String codigoPuesto,
            @RequestParam(required = false) List<Long> idsEvaluaciones) {
        ParametrosReporteDTO params = new ParametrosReporteDTO();
        params.setCodigoPuesto(codigoPuesto);
        params.setIdsEvaluaciones(idsEvaluaciones);
        return ResponseEntity.ok(gestor.obtenerOrdenMerito(params));
    }

    /** Documento descargable (CSV o HTML) del orden de merito. */
    @PostMapping("/orden-merito")
    public ResponseEntity<DocumentoDTO> generarOrdenMerito(@RequestBody ParametrosReporteDTO params) {
        return ResponseEntity.ok(gestor.generarDocumento(TipoReporte.ORDEN_MERITO, params));
    }

    /** Planilla con las claves de acceso de las evaluaciones indicadas. */
    @PostMapping("/claves")
    public ResponseEntity<DocumentoDTO> generarExcelClaves(@RequestBody ParametrosReporteDTO params) {
        return ResponseEntity.ok(gestor.generarDocumento(TipoReporte.EXCEL_CLAVES, params));
    }
}
