package com.capitalhumano.backend.patrones.strategy;

import com.capitalhumano.backend.dto.DocumentoDTO;
import com.capitalhumano.backend.dto.ParametrosReporteDTO;
import com.capitalhumano.backend.gestores.TipoReporte;

/** Patron STRATEGY - algoritmo intercambiable de generacion de documentos de reporte. */
public interface EstrategiaExportacion {

    /** Tipo de reporte que resuelve esta estrategia (clave del mapa del GestorReportes). */
    TipoReporte tipo();

    DocumentoDTO exportar(ParametrosReporteDTO params);
}
