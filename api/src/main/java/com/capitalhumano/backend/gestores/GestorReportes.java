package com.capitalhumano.backend.gestores;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.capitalhumano.backend.dto.DocumentoDTO;
import com.capitalhumano.backend.dto.OrdenMeritoDTO;
import com.capitalhumano.backend.dto.ParametrosReporteDTO;
import com.capitalhumano.backend.excepciones.ReglaNegocioException;
import com.capitalhumano.backend.patrones.strategy.EstrategiaExportacion;
import com.capitalhumano.backend.patrones.strategy.ExportadorOrdenMerito;

/** CU28 - Emitir orden de merito (y planilla de claves). Elige la estrategia segun el tipo de reporte. */
@Service
@Transactional(readOnly = true)
public class GestorReportes {

    private final Map<TipoReporte, EstrategiaExportacion> estrategias = new EnumMap<>(TipoReporte.class);
    private final ExportadorOrdenMerito exportadorOrdenMerito;

    public GestorReportes(List<EstrategiaExportacion> disponibles, ExportadorOrdenMerito exportadorOrdenMerito) {
        for (EstrategiaExportacion e : disponibles) {
            estrategias.put(e.tipo(), e);
        }
        this.exportadorOrdenMerito = exportadorOrdenMerito;
    }

    public DocumentoDTO generarDocumento(TipoReporte tipo, ParametrosReporteDTO params) {
        EstrategiaExportacion estrategia = tipo == null ? null : estrategias.get(tipo);
        if (estrategia == null) {
            throw new ReglaNegocioException("Tipo de reporte no soportado: " + tipo);
        }
        if (params == null) {
            throw new ReglaNegocioException("Debe indicar los parámetros del reporte.");
        }
        return estrategia.exportar(params);
    }

    /** Orden de merito en formato estructurado, para mostrarlo en pantalla. */
    public OrdenMeritoDTO obtenerOrdenMerito(ParametrosReporteDTO params) {
        return exportadorOrdenMerito.calcularOrdenMerito(params);
    }
}
