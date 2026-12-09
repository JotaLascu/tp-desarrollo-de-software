package com.capitalhumano.backend.patrones.strategy;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

import org.springframework.stereotype.Component;

import com.capitalhumano.backend.dao.CandidatoDAO;
import com.capitalhumano.backend.dto.ResultadoImportacionDTO;
import com.capitalhumano.backend.entidades.Candidato;
import com.capitalhumano.backend.entidades.EstadoCuestionario;
import com.capitalhumano.backend.entidades.TipoDocumento;
import com.capitalhumano.backend.excepciones.ReglaNegocioException;

/**
 * Estrategia concreta: importa candidatos desde un CSV (UTF-8, separador coma o punto y coma,
 * primera fila = encabezado). Columnas, en orden:
 * {@code nroCandidato, apellido, nombre, tipoDocumento, nroDocumento, fechaNacimiento, genero,
 * nacionalidad, email, escolaridad}.
 *
 * <p>La importacion sincroniza: crea los nuevos, actualiza los existentes (reactivando los eliminados)
 * y da de baja logica a los candidatos activos que ya no figuran en el archivo, siempre que no tengan un
 * cuestionario ACTIVO o EN_PROCESO. Las filas invalidas se rechazan y se informan, sin abortar el resto.</p>
 */
@Component
public class ImportadorCandidatosCSV implements EstrategiaImportacion {

    static final int COLUMNAS_OBLIGATORIAS = 9;
    private static final Pattern EMAIL = Pattern.compile("^[\\w.+-]+@[\\w-]+(\\.[\\w-]+)+$");
    private static final DateTimeFormatter FECHA_LATINA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final CandidatoDAO candidatoDAO;

    public ImportadorCandidatosCSV(CandidatoDAO candidatoDAO) {
        this.candidatoDAO = candidatoDAO;
    }

    @Override
    public ResultadoImportacionDTO importar(InputStream origen) {
        if (origen == null) {
            throw new ReglaNegocioException("Debe seleccionar un archivo CSV para importar.");
        }
        List<String> lineas = leerLineas(origen);
        if (lineas.size() < 2) {
            throw new ReglaNegocioException("El archivo está vacío o no contiene filas de candidatos.");
        }
        char separador = lineas.get(0).contains(";") ? ';' : ',';

        ResultadoImportacionDTO resultado = new ResultadoImportacionDTO();
        Map<Integer, Candidato> validos = new LinkedHashMap<>();
        Set<String> documentos = new HashSet<>();

        for (int i = 1; i < lineas.size(); i++) {
            String linea = lineas.get(i);
            if (linea.isBlank()) {
                continue;
            }
            int nroFila = i + 1;
            try {
                String[] campos = dividir(linea, separador);
                validarFila(campos);
                Candidato candidato = construir(campos);
                if (validos.containsKey(candidato.getNroCandidato())) {
                    throw new ReglaNegocioException("el número de candidato " + candidato.getNroCandidato()
                            + " está repetido en el archivo");
                }
                String claveDoc = candidato.getTipoDocumento() + "-" + candidato.getNroDocumento();
                if (!documentos.add(claveDoc)) {
                    throw new ReglaNegocioException("el documento " + claveDoc + " está repetido en el archivo");
                }
                validos.put(candidato.getNroCandidato(), candidato);
            } catch (ReglaNegocioException e) {
                resultado.getFilasRechazadas().add("Fila " + nroFila + ": " + e.getMessage());
            }
        }

        if (validos.isEmpty()) {
            throw new ReglaNegocioException("El archivo no contiene ninguna fila válida.",
                    resultado.getFilasRechazadas());
        }
        sincronizar(validos, resultado);
        return resultado;
    }

    private void sincronizar(Map<Integer, Candidato> validos, ResultadoImportacionDTO resultado) {
        for (Candidato nuevo : validos.values()) {
            Candidato existente = candidatoDAO.buscarPorNro(String.valueOf(nuevo.getNroCandidato()));
            if (existente == null) {
                candidatoDAO.guardar(nuevo);
                resultado.setCantidadCreados(resultado.getCantidadCreados() + 1);
            } else {
                copiarDatos(nuevo, existente);
                existente.setEliminado(false);
                candidatoDAO.actualizar(existente);
                resultado.setCantidadActualizados(resultado.getCantidadActualizados() + 1);
            }
        }
        for (Candidato activo : candidatoDAO.buscar("", "", "")) {
            if (!validos.containsKey(activo.getNroCandidato()) && !tieneCuestionarioVigente(activo)) {
                candidatoDAO.eliminar(activo);
                resultado.setCantidadEliminados(resultado.getCantidadEliminados() + 1);
            }
        }
    }

    private boolean tieneCuestionarioVigente(Candidato c) {
        return c.getCuestionarios() != null && c.getCuestionarios().stream()
                .anyMatch(q -> q.getEstado() == EstadoCuestionario.ACTIVO
                        || q.getEstado() == EstadoCuestionario.EN_PROCESO);
    }

    private void copiarDatos(Candidato origen, Candidato destino) {
        destino.setApellido(origen.getApellido());
        destino.setNombre(origen.getNombre());
        destino.setTipoDocumento(origen.getTipoDocumento());
        destino.setNroDocumento(origen.getNroDocumento());
        destino.setFechaNacimiento(origen.getFechaNacimiento());
        destino.setGenero(origen.getGenero());
        destino.setNacionalidad(origen.getNacionalidad());
        destino.setEmail(origen.getEmail());
        destino.setEscolaridad(origen.getEscolaridad());
    }

    /** Valida una fila ya dividida; lanza {@link ReglaNegocioException} con el motivo del rechazo. */
    void validarFila(String[] c) {
        if (c.length < COLUMNAS_OBLIGATORIAS) {
            throw new ReglaNegocioException("se esperaban al menos " + COLUMNAS_OBLIGATORIAS + " columnas");
        }
        if (!c[0].matches("\\d{1,9}") || Integer.parseInt(c[0]) <= 0) {
            throw new ReglaNegocioException("el número de candidato debe ser un entero positivo");
        }
        exigirTexto(c[1], "apellido", 100);
        exigirTexto(c[2], "nombre", 100);
        try {
            TipoDocumento.valueOf(c[3].trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new ReglaNegocioException("tipo de documento inválido (DNI, LE, LC o PP)");
        }
        exigirTexto(c[4], "número de documento", 30);
        parsearFecha(c[5]);
        if (!c[6].trim().equalsIgnoreCase("H") && !c[6].trim().equalsIgnoreCase("M")) {
            throw new ReglaNegocioException("el género debe ser H o M");
        }
        exigirTexto(c[7], "nacionalidad", 80);
        if (!EMAIL.matcher(c[8].trim()).matches() || c[8].trim().length() > 150) {
            throw new ReglaNegocioException("email inválido");
        }
    }

    private void exigirTexto(String valor, String campo, int max) {
        if (valor == null || valor.isBlank()) {
            throw new ReglaNegocioException("el campo " + campo + " es obligatorio");
        }
        if (valor.trim().length() > max) {
            throw new ReglaNegocioException("el campo " + campo + " supera los " + max + " caracteres");
        }
    }

    private LocalDate parsearFecha(String texto) {
        String t = texto.trim();
        try {
            return t.contains("/") ? LocalDate.parse(t, FECHA_LATINA) : LocalDate.parse(t);
        } catch (DateTimeParseException e) {
            throw new ReglaNegocioException("fecha de nacimiento inválida (use yyyy-MM-dd o dd/MM/yyyy)");
        }
    }

    private Candidato construir(String[] c) {
        Candidato cand = new Candidato();
        cand.setNroCandidato(Integer.parseInt(c[0]));
        cand.setApellido(c[1].trim());
        cand.setNombre(c[2].trim());
        cand.setTipoDocumento(TipoDocumento.valueOf(c[3].trim().toUpperCase()));
        cand.setNroDocumento(c[4].trim());
        cand.setFechaNacimiento(parsearFecha(c[5]));
        cand.setGenero(c[6].trim().toUpperCase());
        cand.setNacionalidad(c[7].trim());
        cand.setEmail(c[8].trim());
        cand.setEscolaridad(c.length > 9 && !c[9].isBlank() ? c[9].trim() : null);
        cand.setEliminado(false);
        return cand;
    }

    private List<String> leerLineas(InputStream origen) {
        List<String> lineas = new ArrayList<>();
        try (BufferedReader br = new BufferedReader(new InputStreamReader(origen, StandardCharsets.UTF_8))) {
            String linea;
            boolean primera = true;
            while ((linea = br.readLine()) != null) {
                if (primera && linea.startsWith("\uFEFF")) {
                    linea = linea.substring(1); // BOM
                }
                primera = false;
                lineas.add(linea);
            }
        } catch (IOException e) {
            throw new ReglaNegocioException("No se pudo leer el archivo CSV.");
        }
        return lineas;
    }

    /** Divide una linea respetando campos entre comillas dobles. */
    static String[] dividir(String linea, char separador) {
        List<String> campos = new ArrayList<>();
        StringBuilder actual = new StringBuilder();
        boolean entreComillas = false;
        for (int i = 0; i < linea.length(); i++) {
            char ch = linea.charAt(i);
            if (ch == '"') {
                if (entreComillas && i + 1 < linea.length() && linea.charAt(i + 1) == '"') {
                    actual.append('"');
                    i++;
                } else {
                    entreComillas = !entreComillas;
                }
            } else if (ch == separador && !entreComillas) {
                campos.add(actual.toString());
                actual.setLength(0);
            } else {
                actual.append(ch);
            }
        }
        campos.add(actual.toString());
        return campos.toArray(new String[0]);
    }
}
