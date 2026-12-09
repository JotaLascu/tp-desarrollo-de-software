package com.capitalhumano.backend.patrones.strategy;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;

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

    public ExportadorOrdenMerito(PuestoDAO puestoDAO, ResultadoDAO resultadoDAO) {
        this.puestoDAO = puestoDAO;
        this.resultadoDAO = resultadoDAO;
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
        return dto;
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

    private String aCsv(OrdenMeritoDTO o) {
        StringBuilder sb = new StringBuilder("\uFEFF");
        sb.append("Posición;Nro candidato;Apellido;Nombre;Documento;Email;Puntaje total;Resultado\n");
        for (OrdenMeritoItemDTO i : o.getRanking()) {
            sb.append(i.getPosicion()).append(';')
              .append(i.getNroCandidato()).append(';')
              .append(csv(i.getApellido())).append(';')
              .append(csv(i.getNombre())).append(';')
              .append(csv(i.getTipoDocumento() + " " + i.getNroDocumento())).append(';')
              .append(csv(i.getEmail())).append(';')
              .append(String.format(Locale.ROOT, "%.2f", i.getPuntajeTotal())).append(';')
              .append(Boolean.TRUE.equals(i.getAprobado()) ? "APROBADO" : "NO APROBADO")
              .append('\n');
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

    private String aHtml(OrdenMeritoDTO o) {
        StringBuilder sb = new StringBuilder();
        sb.append("<!DOCTYPE html><html lang=\"es\"><head><meta charset=\"UTF-8\"><title>Orden de mérito - ")
          .append(html(o.getNombrePuesto())).append("</title><style>body{font-family:Arial,sans-serif;margin:2rem}")
          .append("table{border-collapse:collapse;width:100%}th,td{border:1px solid #999;padding:6px 10px;text-align:left}")
          .append("th{background:#eee}.ok{color:#0a6b2d;font-weight:bold}.no{color:#a11;font-weight:bold}</style></head><body>");
        sb.append("<h1>Orden de mérito</h1><p><strong>Puesto:</strong> ").append(html(o.getNombrePuesto()))
          .append(" (").append(html(o.getCodigoPuesto())).append(")<br><strong>Empresa:</strong> ")
          .append(html(o.getNombreEmpresa())).append("<br><strong>Evaluados:</strong> ").append(o.getTotalEvaluados())
          .append(" &middot; <strong>Aprobados:</strong> ").append(o.getTotalAprobados()).append("</p>");
        sb.append("<table><thead><tr><th>#</th><th>Candidato</th><th>Documento</th><th>Puntaje</th><th>Resultado</th></tr></thead><tbody>");
        for (OrdenMeritoItemDTO i : o.getRanking()) {
            boolean ok = Boolean.TRUE.equals(i.getAprobado());
            sb.append("<tr><td>").append(i.getPosicion()).append("</td><td>").append(html(i.getApellido()))
              .append(", ").append(html(i.getNombre())).append("</td><td>").append(html(i.getTipoDocumento()))
              .append(' ').append(html(i.getNroDocumento())).append("</td><td>")
              .append(String.format(Locale.ROOT, "%.2f", i.getPuntajeTotal())).append("</td><td class=\"")
              .append(ok ? "ok" : "no").append("\">").append(ok ? "Aprobado" : "No aprobado").append("</td></tr>");
        }
        sb.append("</tbody></table></body></html>");
        return sb.toString();
    }

    private String html(String s) {
        return s == null ? "" : s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }
}
