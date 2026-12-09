package com.capitalhumano.backend.patrones.strategy;

import java.io.InputStream;

import com.capitalhumano.backend.dto.ResultadoImportacionDTO;

/** Patron STRATEGY - algoritmo intercambiable de importacion de candidatos (CSV, Excel, API...). */
public interface EstrategiaImportacion {

    ResultadoImportacionDTO importar(InputStream origen);
}
