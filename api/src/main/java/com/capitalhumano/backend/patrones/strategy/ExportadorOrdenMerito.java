package com.capitalhumano.backend.patrones.strategy;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import com.capitalhumano.backend.dao.CuestionarioDAO;
import com.capitalhumano.backend.dao.EvaluacionDAO;
import com.capitalhumano.backend.dao.PuestoDAO;
import com.capitalhumano.backend.dao.ResultadoDAO;
import com.capitalhumano.backend.dto.CompetenciaPuntajeDTO;
import com.capitalhumano.backend.dto.DocumentoDTO;
import com.capitalhumano.backend.dto.OrdenMeritoDTO;
import com.capitalhumano.backend.dto.OrdenMeritoItemDTO;
import com.capitalhumano.backend.dto.ParametrosReporteDTO;
import com.capitalhumano.backend.entidades.Candidato;
import com.capitalhumano.backend.entidades.CompetenciaRequerida;
import com.capitalhumano.backend.entidades.Cuestionario;
import com.capitalhumano.backend.entidades.EstadoCuestionario;
import com.capitalhumano.backend.entidades.Evaluacion;
import com.capitalhumano.backend.entidades.Puesto;
import com.capitalhumano.backend.entidades.Resultado;
import com.capitalhumano.backend.entidades.ResultadoCompetencia;
import com.capitalhumano.backend.excepciones.RecursoNoEncontradoException;
import com.capitalhumano.backend.excepciones.ReglaNegocioException;
import com.capitalhumano.backend.gestores.TipoReporte;

/**
 * Estrategia concreta: orden de merito de un puesto. Rankea por puntaje total descendente (desempate por
 * apellido) a los candidatos con cuestionario completo, e indica si aprueban segun los puntajes minimos.
 * Soporta los formatos CSV (por defecto) y HTML imprimible.
 */
@Component
public class ExportadorOrdenMerito implements EstrategiaExportacion {

    private final PuestoDAO puestoDAO;
    private final ResultadoDAO resultadoDAO;
    private final EvaluacionDAO evaluacionDAO;
    private final CuestionarioDAO cuestionarioDAO;

    /** Version reducida: solo el ranking de los cuestionarios completos (sin agrupar el resto por estado). */
    public ExportadorOrdenMerito(PuestoDAO puestoDAO, ResultadoDAO resultadoDAO) {
        this(puestoDAO, resultadoDAO, null, null);
    }

    @Autowired
    public ExportadorOrdenMerito(PuestoDAO puestoDAO, ResultadoDAO resultadoDAO,
            EvaluacionDAO evaluacionDAO, CuestionarioDAO cuestionarioDAO) {
        this.puestoDAO = puestoDAO;
        this.resultadoDAO = resultadoDAO;
        this.evaluacionDAO = evaluacionDAO;
        this.cuestionarioDAO = cuestionarioDAO;
    }

    @Override
    public TipoReporte tipo() {
        return TipoReporte.ORDEN_MERITO;
    }

    @Override
    public DocumentoDTO exportar(ParametrosReporteDTO params) {
        OrdenMeritoDTO orden = calcularOrdenMerito(params);
        String formato = params.getFormato() == null ? "CSV" : params.getFormato().trim().toUpperCase(Locale.ROOT);
        DocumentoDTO doc = new DocumentoDTO();
        String base = "orden_merito_" + orden.getCodigoPuesto();
        switch (formato) {
            case "CSV":
                doc.setContenido(aCsv(orden).getBytes(StandardCharsets.UTF_8));
                doc.setExtension("csv");
                doc.setContentType("text/csv; charset=UTF-8");
                break;
            case "HTML":
                doc.setContenido(aHtml(orden).getBytes(StandardCharsets.UTF_8));
                doc.setExtension("html");
                doc.setContentType("text/html; charset=UTF-8");
                break;
            default:
                throw new ReglaNegocioException("Formato de reporte no soportado: " + params.getFormato()
                        + ". Use CSV o HTML.");
        }
        doc.setNombreArchivo(base + "." + doc.getExtension());
        return doc;
    }

    /**
     * Calcula el orden de merito (modelo de la vista y de la exportacion).
     *
     * @throws RecursoNoEncontradoException si el puesto no existe
     */
    public OrdenMeritoDTO calcularOrdenMerito(ParametrosReporteDTO params) {
        if (params == null || params.getCodigoPuesto() == null || params.getCodigoPuesto().isBlank()) {
            throw new ReglaNegocioException("Debe seleccionar un puesto para emitir el orden de mérito.");
        }
        Puesto puesto = puestoDAO.buscarPorCodigo(params.getCodigoPuesto().trim());
        if (puesto == null) {
            throw new RecursoNoEncontradoException(
                    "No se encontró el puesto con código " + params.getCodigoPuesto() + ".");
        }
        List<Resultado> resultados = new ArrayList<>(resultadoDAO.listarPorPuesto(puesto.getCodigo()));
        List<Long> filtro = params.getIdsEvaluaciones();
        if (filtro != null && !filtro.isEmpty()) {
            resultados = resultados.stream()
                    .filter(r -> r.getCuestionario() != null && r.getCuestionario().getEvaluacion() != null
                            && filtro.contains(r.getCuestionario().getEvaluacion().getIdEvaluacion()))
                    .collect(Collectors.toList());
        }
        resultados = resultados.stream()
                .filter(r -> r.getCuestionario() != null && r.getCuestionario().getCandidato() != null)
                .sorted(Comparator.comparing((Resultado r) -> valor(r.getPuntajeTotal())).reversed()
                        .thenComparing(r -> r.getCuestionario().getCandidato().getApellido()))
                .collect(Collectors.toList());

        OrdenMeritoDTO dto = new OrdenMeritoDTO();
        dto.setCodigoPuesto(puesto.getCodigo());
        dto.setNombrePuesto(puesto.getNombre());
        dto.setNombreEmpresa(puesto.getEmpresa() != null ? puesto.getEmpresa().getNombre() : "");
        int posicion = 1;
        int aprobados = 0;
        for (Resultado r : resultados) {
            OrdenMeritoItemDTO item = armarItem(r, puesto, posicion++);
            if (Boolean.TRUE.equals(item.getAprobado())) {
                aprobados++;
            }
            dto.getRanking().add(item);
        }
        dto.setTotalEvaluados(dto.getRanking().size());
        dto.setTotalAprobados(aprobados);
        dto.getOtros().addAll(cuestionariosNoCompletos(puesto, filtro));
        return dto;
    }

    /**
     * Resto de los candidatos: cuestionarios de las evaluaciones seleccionadas (o de todas las del puesto) que
     * no estan completos, ordenados por estado y apellido para que la vista los agrupe por estado.
     */
    private List<OrdenMeritoItemDTO> cuestionariosNoCompletos(Puesto puesto, List<Long> filtro) {
        if (evaluacionDAO == null || cuestionarioDAO == null) {
            return new ArrayList<>();
        }
        List<Long> ids = (filtro != null && !filtro.isEmpty())
                ? filtro
                : evaluacionDAO.buscarPorPuesto(puesto.getCodigo()).stream()
                        .map(Evaluacion::getIdEvaluacion)
                        .collect(Collectors.toList());
        return cuestionarioDAO.buscarPorEvaluaciones(ids).stream()
                .filter(c -> c.getEstado() != EstadoCuestionario.COMPLETO && c.getCandidato() != null)
                .filter(c -> c.getEvaluacion() != null && c.getEvaluacion().getPuesto() != null
                        && puesto.getCodigo().equals(c.getEvaluacion().getPuesto().getCodigo()))
                .sorted(Comparator.comparing((Cuestionario c) -> c.getEstado().ordinal())
                        .thenComparing(c -> c.getCandidato().getApellido()))
                .map(this::armarItemNoCompleto)
                .collect(Collectors.toList());
    }

    private OrdenMeritoItemDTO armarItemNoCompleto(Cuestionario cuest) {
        Candidato cand = cuest.getCandidato();
        OrdenMeritoItemDTO item = new OrdenMeritoItemDTO();
        item.setNroCandidato(cand.getNroCandidato());
        item.setApellido(cand.getApellido());
        item.setNombre(cand.getNombre());
        item.setTipoDocumento(cand.getTipoDocumento() != null ? cand.getTipoDocumento().name() : "");
        item.setNroDocumento(cand.getNroDocumento());
        item.setEmail(cand.getEmail());
        item.setAprobado(false);
        item.setEstadoCuestionario(cuest.getEstado().name());
        completarDatosAdicionales(item, cuest);
        return item;
    }

    /** Datos adicionales del cuestionario: fecha de inicio y fin, ultimo ingreso y cantidad de accesos. */
    private void completarDatosAdicionales(OrdenMeritoItemDTO item, Cuestionario cuest) {
        item.setFechaInicio(cuest.getFechaInicio());
        item.setFechaFin(cuest.getFechaFin());
        item.setUltimoIngreso(cuest.getUltimoIngreso());
        item.setCantidadAccesos(cuest.getCantidadAccesos());
    }

    private OrdenMeritoItemDTO armarItem(Resultado r, Puesto puesto, int posicion) {
        Cuestionario cuest = r.getCuestionario();
        Candidato cand = cuest.getCandidato();
        OrdenMeritoItemDTO item = new OrdenMeritoItemDTO();
        item.setPosicion(posicion);
        item.setNroCandidato(cand.getNroCandidato());
        item.setApellido(cand.getApellido());
        item.setNombre(cand.getNombre());
        item.setTipoDocumento(cand.getTipoDocumento() != null ? cand.getTipoDocumento().name() : "");
        item.setNroDocumento(cand.getNroDocumento());
        item.setEmail(cand.getEmail());
        item.setPuntajeTotal(redondear(r.getPuntajeTotal()));
        item.setAprobado(Boolean.TRUE.equals(r.evaluarAprobacion(puesto)));
        item.setEstadoCuestionario(cuest.getEstado() != null ? cuest.getEstado().name() : "");
        item.setFechaCalculo(r.getFechaCalculo());
        completarDatosAdicionales(item, cuest);
        if (r.getResultadosCompetencia() != null) {
            for (ResultadoCompetencia rc : r.getResultadosCompetencia()) {
                CompetenciaPuntajeDTO cp = new CompetenciaPuntajeDTO();
                cp.setCodigo(rc.getCompetencia().getCodigo());
                cp.setNombre(rc.getCompetencia().getNombre());
                cp.setPuntaje(redondear(rc.getPuntajeObtenido()));
                cp.setPuntajeMinimo(minimoRequerido(puesto, rc.getCompetencia().getCodigo()));
                item.getDetalleCompetencias().add(cp);
            }
        }
        return item;
    }

    private Double minimoRequerido(Puesto puesto, String codigoCompetencia) {
        if (puesto.getCompetenciasRequeridas() == null) {
            return null;
        }
        return puesto.getCompetenciasRequeridas().stream()
                .filter(cr -> cr.getCompetencia() != null && codigoCompetencia.equals(cr.getCompetencia().getCodigo()))
                .map(CompetenciaRequerida::getPuntajeMinimo)
                .findFirst()
                .orElse(null);
    }

    private double valor(Double d) {
        return d == null ? 0.0 : d;
    }

    private double redondear(Double d) {
        return Math.round(valor(d) * 100.0) / 100.0;
    }

    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    /** Estados del resto de los cuestionarios, en el orden en que se agrupan en el reporte. */
    private static final Map<String, String> ESTADOS_RESTO = new LinkedHashMap<>();
    static {
        ESTADOS_RESTO.put("EN_PROCESO", "En proceso");
        ESTADOS_RESTO.put("ACTIVO", "Activos (todavía no iniciaron)");
        ESTADOS_RESTO.put("INCOMPLETO", "Incompletos");
        ESTADOS_RESTO.put("SIN_CONTESTAR", "Sin contestar");
    }

    private String fecha(LocalDateTime f) {
        return f == null ? "-" : f.format(FECHA);
    }

    private String accesos(Integer n) {
        return n == null ? "-" : String.valueOf(n);
    }

    private List<OrdenMeritoItemDTO> conMinimos(OrdenMeritoDTO o, boolean aprobados) {
        return o.getRanking().stream()
                .filter(i -> Boolean.TRUE.equals(i.getAprobado()) == aprobados)
                .collect(Collectors.toList());
    }

    private List<OrdenMeritoItemDTO> delEstado(OrdenMeritoDTO o, String estado) {
        return o.getOtros().stream()
                .filter(i -> estado.equals(i.getEstadoCuestionario()))
                .collect(Collectors.toList());
    }

    private void filaCsvCompleto(StringBuilder sb, String posicion, OrdenMeritoItemDTO i) {
        sb.append(posicion).append(';')
          .append(i.getNroCandidato()).append(';')
          .append(csv(i.getApellido())).append(';')
          .append(csv(i.getNombre())).append(';')
          .append(csv(i.getTipoDocumento() + " " + i.getNroDocumento())).append(';')
          .append(csv(i.getEmail())).append(';')
          .append(String.format(Locale.ROOT, "%.2f", i.getPuntajeTotal())).append(';')
          .append(Boolean.TRUE.equals(i.getAprobado()) ? "APROBADO" : "NO APROBADO").append(';')
          .append(fecha(i.getFechaInicio())).append(';')
          .append(fecha(i.getFechaFin())).append(';')
          .append(accesos(i.getCantidadAccesos()))
          .append('\n');
    }

    private String aCsv(OrdenMeritoDTO o) {
        StringBuilder sb = new StringBuilder("\uFEFF");
        String encabezadoCompletos = "Posición;Nro candidato;Apellido;Nombre;Documento;Email;Puntaje total;Resultado;Fecha inicio;Fecha fin;Accesos\n";

        sb.append("ORDEN DE MÉRITO\n").append(encabezadoCompletos);
        int pos = 1;
        for (OrdenMeritoItemDTO i : conMinimos(o, true)) {
            filaCsvCompleto(sb, String.valueOf(pos++), i);
        }

        List<OrdenMeritoItemDTO> sinMinimo = conMinimos(o, false);
        if (!sinMinimo.isEmpty()) {
            sb.append("\nCOMPLETARON PERO NO ALCANZARON LOS PUNTAJES MÍNIMOS\n").append(encabezadoCompletos);
            for (OrdenMeritoItemDTO i : sinMinimo) {
                filaCsvCompleto(sb, "", i);
            }
        }

        for (Map.Entry<String, String> e : ESTADOS_RESTO.entrySet()) {
            List<OrdenMeritoItemDTO> items = delEstado(o, e.getKey());
            if (items.isEmpty()) {
                continue;
            }
            sb.append('\n').append(e.getValue().toUpperCase(Locale.ROOT)).append('\n')
              .append("Estado;Nro candidato;Apellido;Nombre;Documento;Email;Fecha inicio;Último ingreso;Accesos\n");
            for (OrdenMeritoItemDTO i : items) {
                sb.append(csv(e.getValue())).append(';')
                  .append(i.getNroCandidato()).append(';')
                  .append(csv(i.getApellido())).append(';')
                  .append(csv(i.getNombre())).append(';')
                  .append(csv(i.getTipoDocumento() + " " + i.getNroDocumento())).append(';')
                  .append(csv(i.getEmail())).append(';')
                  .append(fecha(i.getFechaInicio())).append(';')
                  .append(fecha(i.getUltimoIngreso())).append(';')
                  .append(accesos(i.getCantidadAccesos()))
                  .append('\n');
            }
        }
        return sb.toString();
    }

    private String csv(String s) {
        if (s == null) {
            return "";
        }
        String limpio = s.replace("\"", "\"\"");
        return limpio.contains(";") || limpio.contains("\n") || limpio.contains("\"") ? "\"" + limpio + "\"" : limpio;
    }

    private void tablaHtmlCompletos(StringBuilder sb, List<OrdenMeritoItemDTO> items, boolean numerar) {
        sb.append("<table><thead><tr><th>#</th><th>Candidato</th><th>Documento</th><th>Puntaje</th><th>Resultado</th>")
          .append("<th>Fecha inicio</th><th>Fecha fin</th><th>Accesos</th></tr></thead><tbody>");
        int pos = 1;
        for (OrdenMeritoItemDTO i : items) {
            boolean ok = Boolean.TRUE.equals(i.getAprobado());
            sb.append("<tr><td>").append(numerar ? String.valueOf(pos++) : "").append("</td><td>")
              .append(html(i.getApellido())).append(", ").append(html(i.getNombre())).append("</td><td>")
              .append(html(i.getTipoDocumento())).append(' ').append(html(i.getNroDocumento())).append("</td><td>")
              .append(String.format(Locale.ROOT, "%.2f", i.getPuntajeTotal())).append("</td><td class=\"")
              .append(ok ? "ok" : "no").append("\">").append(ok ? "Aprobado" : "No aprobado").append("</td><td>")
              .append(fecha(i.getFechaInicio())).append("</td><td>")
              .append(fecha(i.getFechaFin())).append("</td><td>")
              .append(accesos(i.getCantidadAccesos())).append("</td></tr>");
        }
        sb.append("</tbody></table>");
    }

    private String aHtml(OrdenMeritoDTO o) {
        StringBuilder sb = new StringBuilder();
        sb.append("<!DOCTYPE html><html lang=\"es\"><head><meta charset=\"UTF-8\"><title>Orden de mérito - ")
          .append(html(o.getNombrePuesto())).append("</title><style>body{font-family:Arial,sans-serif;margin:2rem}")
          .append("table{border-collapse:collapse;width:100%;margin-bottom:1rem}th,td{border:1px solid #999;padding:6px 10px;text-align:left}")
          .append("th{background:#eee}.ok{color:#0a6b2d;font-weight:bold}.no{color:#a11;font-weight:bold}</style></head><body>");
        sb.append("<h1>Orden de mérito</h1><p><strong>Puesto:</strong> ").append(html(o.getNombrePuesto()))
          .append(" (").append(html(o.getCodigoPuesto())).append(")<br><strong>Empresa:</strong> ")
          .append(html(o.getNombreEmpresa())).append("<br><strong>Completaron:</strong> ").append(o.getTotalEvaluados())
          .append(" &middot; <strong>Alcanzaron los mínimos:</strong> ").append(o.getTotalAprobados())
          .append(" &middot; <strong>Sin completar:</strong> ").append(o.getOtros().size()).append("</p>");

        sb.append("<h2>Orden de mérito</h2>");
        List<OrdenMeritoItemDTO> aprobados = conMinimos(o, true);
        if (aprobados.isEmpty()) {
            sb.append("<p>Ningún candidato con el cuestionario completo alcanzó los puntajes mínimos.</p>");
        } else {
            tablaHtmlCompletos(sb, aprobados, true);
        }

        List<OrdenMeritoItemDTO> sinMinimo = conMinimos(o, false);
        if (!sinMinimo.isEmpty()) {
            sb.append("<h2>Completaron pero no alcanzaron los puntajes mínimos</h2>");
            tablaHtmlCompletos(sb, sinMinimo, false);
        }

        for (Map.Entry<String, String> e : ESTADOS_RESTO.entrySet()) {
            List<OrdenMeritoItemDTO> items = delEstado(o, e.getKey());
            if (items.isEmpty()) {
                continue;
            }
            sb.append("<h2>").append(html(e.getValue())).append(" (").append(items.size()).append(")</h2>")
              .append("<table><thead><tr><th>Candidato</th><th>Documento</th><th>Fecha inicio</th>")
              .append("<th>Último ingreso</th><th>Accesos</th></tr></thead><tbody>");
            for (OrdenMeritoItemDTO i : items) {
                sb.append("<tr><td>").append(html(i.getApellido())).append(", ").append(html(i.getNombre()))
                  .append("</td><td>").append(html(i.getTipoDocumento())).append(' ').append(html(i.getNroDocumento()))
                  .append("</td><td>").append(fecha(i.getFechaInicio())).append("</td><td>")
                  .append(fecha(i.getUltimoIngreso())).append("</td><td>")
                  .append(accesos(i.getCantidadAccesos())).append("</td></tr>");
            }
            sb.append("</tbody></table>");
        }
        sb.append("</body></html>");
        return sb.toString();
    }

    private String html(String s) {
        return s == null ? "" : s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }
}
