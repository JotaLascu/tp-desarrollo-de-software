package com.capitalhumano.backend.patrones.strategy;

import java.nio.charset.StandardCharsets;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;

import com.capitalhumano.backend.dao.CuestionarioDAO;
import com.capitalhumano.backend.dto.DocumentoDTO;
import com.capitalhumano.backend.dto.ParametrosReporteDTO;
import com.capitalhumano.backend.entidades.Candidato;
import com.capitalhumano.backend.entidades.Cuestionario;
import com.capitalhumano.backend.excepciones.ReglaNegocioException;
import com.capitalhumano.backend.gestores.TipoReporte;

/**
 * Estrategia concreta: planilla (CSV compatible con Excel, separador ';') con las claves de acceso de los
 * cuestionarios de una o mas evaluaciones, para entregar a los candidatos.
 */
@Component
public class ExportadorExcelClaves implements EstrategiaExportacion {

    private final CuestionarioDAO cuestionarioDAO;

    public ExportadorExcelClaves(CuestionarioDAO cuestionarioDAO) {
        this.cuestionarioDAO = cuestionarioDAO;
    }

    @Override
    public TipoReporte tipo() {
        return TipoReporte.EXCEL_CLAVES;
    }

    @Override
    public DocumentoDTO exportar(ParametrosReporteDTO params) {
        if (params == null || params.getIdsEvaluaciones() == null || params.getIdsEvaluaciones().isEmpty()) {
            throw new ReglaNegocioException("Debe indicar al menos una evaluación para exportar las claves.");
        }
        List<Cuestionario> cuestionarios = cuestionarioDAO.buscarPorEvaluaciones(params.getIdsEvaluaciones())
                .stream()
                .sorted(Comparator.comparing((Cuestionario c) -> c.getCandidato().getApellido())
                        .thenComparing(c -> c.getCandidato().getNombre()))
                .collect(Collectors.toList());

        StringBuilder sb = new StringBuilder("\uFEFF");
        sb.append("Nro candidato;Apellido;Nombre;Tipo documento;Nro documento;Clave de acceso;Estado\n");
        for (Cuestionario c : cuestionarios) {
            Candidato cand = c.getCandidato();
            sb.append(cand.getNroCandidato()).append(';')
              .append(cand.getApellido()).append(';')
              .append(cand.getNombre()).append(';')
              .append(cand.getTipoDocumento()).append(';')
              .append(cand.getNroDocumento()).append(';')
              .append(c.getClaveAcceso()).append(';')
              .append(c.getEstado()).append('\n');
        }
        DocumentoDTO doc = new DocumentoDTO();
        doc.setContenido(sb.toString().getBytes(StandardCharsets.UTF_8));
        doc.setExtension("csv");
        doc.setNombreArchivo("claves_acceso.csv");
        doc.setContentType("text/csv; charset=UTF-8");
        return doc;
    }
}
