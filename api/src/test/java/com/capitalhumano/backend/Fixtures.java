package com.capitalhumano.backend;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

import com.capitalhumano.backend.entidades.Candidato;
import com.capitalhumano.backend.entidades.Competencia;
import com.capitalhumano.backend.entidades.CompetenciaRequerida;
import com.capitalhumano.backend.entidades.CompetenciaTecnica;
import com.capitalhumano.backend.entidades.Consultor;
import com.capitalhumano.backend.entidades.Empresa;
import com.capitalhumano.backend.entidades.Factor;
import com.capitalhumano.backend.entidades.ItemOpcion;
import com.capitalhumano.backend.entidades.OpcionRespuesta;
import com.capitalhumano.backend.entidades.PonderacionPregunta;
import com.capitalhumano.backend.entidades.Pregunta;
import com.capitalhumano.backend.entidades.Puesto;
import com.capitalhumano.backend.entidades.TipoDocumento;

/** Objetos de dominio de prueba compartidos por los tests unitarios. */
public final class Fixtures {

    private static final AtomicLong IDS = new AtomicLong(1000);

    private Fixtures() {
    }

    public static OpcionRespuesta opcionLikert() {
        OpcionRespuesta o = new OpcionRespuesta();
        o.setIdOpcionRespuesta(1L);
        o.setNombre("Likert 1 a 5");
        o.setActivo(true);
        o.setItems(new ArrayList<>());
        for (int i = 1; i <= 5; i++) {
            ItemOpcion it = new ItemOpcion();
            it.setIdItemOpcion(10L + i);
            it.setDescripcion("Nivel " + i);
            it.setOrden(i);
            it.setOpcionRespuesta(o);
            o.getItems().add(it);
        }
        return o;
    }

    public static Empresa empresa(String nombre) {
        Empresa e = new Empresa();
        e.setIdEmpresa(1L);
        e.setNombre(nombre);
        e.setActivo(true);
        return e;
    }

    public static Consultor consultor(String id) {
        Consultor c = new Consultor();
        c.setIdUsuario(id);
        c.setActivo(true);
        return c;
    }

    public static Candidato candidato(int nro, String apellido, String nombre) {
        Candidato c = new Candidato();
        c.setNroCandidato(nro);
        c.setApellido(apellido);
        c.setNombre(nombre);
        c.setTipoDocumento(TipoDocumento.DNI);
        c.setNroDocumento("3000000" + nro);
        c.setFechaNacimiento(LocalDate.of(1990, 1, 1));
        c.setGenero("M");
        c.setNacionalidad("Argentina");
        c.setEmail(nombre.toLowerCase() + "@example.com");
        c.setEliminado(false);
        c.setCuestionarios(new ArrayList<>());
        return c;
    }

    public static Competencia competencia(String codigo, String nombre) {
        CompetenciaTecnica c = new CompetenciaTecnica();
        c.setCodigo(codigo);
        c.setNombre(nombre);
        c.setTecnologia("Java");
        c.setActivo(true);
        c.setFactores(new ArrayList<>());
        return c;
    }

    /** Agrega a la competencia un factor activo con {@code cantPreguntas} preguntas activas (ponderaciones 2 x 5). */
    public static Factor factor(Competencia comp, String codigo, int orden, int cantPreguntas, OpcionRespuesta op) {
        Factor f = new Factor();
        f.setCodigo(codigo);
        f.setNombre("Factor " + codigo);
        f.setNumeroOrden(orden);
        f.setActivo(true);
        f.setCompetencia(comp);
        f.setPreguntas(new ArrayList<>());
        for (int i = 1; i <= cantPreguntas; i++) {
            f.getPreguntas().add(pregunta(f, op, codigo + "_P" + i));
        }
        comp.getFactores().add(f);
        return f;
    }

    public static Pregunta pregunta(Factor f, OpcionRespuesta op, String nombre) {
        Pregunta p = new Pregunta();
        p.setIdPregunta(IDS.incrementAndGet());
        p.setNombre(nombre);
        p.setEnunciado("ENUNCIADO " + nombre);
        p.setActivo(true);
        p.setFactor(f);
        p.setOpcionRespuesta(op);
        p.setPonderaciones(new ArrayList<>());
        for (ItemOpcion it : op.getItems()) {
            p.getPonderaciones().add(new PonderacionPregunta(p, it, 2.0));
        }
        return p;
    }

    /** Puesto evaluable: 2 competencias, 1 factor cada una con 3 preguntas; minimo 5.0 en ambas. */
    public static Puesto puestoEvaluable() {
        OpcionRespuesta op = opcionLikert();
        Puesto puesto = new Puesto();
        puesto.setCodigo("DEV");
        puesto.setNombre("Desarrollador");
        puesto.setActivo(true);
        puesto.setEmpresa(empresa("ACME"));
        puesto.setCompetenciasRequeridas(new ArrayList<>());
        Competencia c1 = competencia("C1", "Competencia uno");
        Competencia c2 = competencia("C2", "Competencia dos");
        factor(c1, "F1", 1, 3, op);
        factor(c2, "F2", 1, 3, op);
        puesto.getCompetenciasRequeridas().add(new CompetenciaRequerida(puesto, c1, 5.0));
        puesto.getCompetenciasRequeridas().add(new CompetenciaRequerida(puesto, c2, 5.0));
        return puesto;
    }

    public static List<String> lista(String... xs) {
        return new ArrayList<>(List.of(xs));
    }
}
