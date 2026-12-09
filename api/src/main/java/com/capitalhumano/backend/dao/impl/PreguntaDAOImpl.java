package com.capitalhumano.backend.dao.impl;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import com.capitalhumano.backend.dao.PreguntaDAO;
import com.capitalhumano.backend.entidades.PonderacionPregunta;
import com.capitalhumano.backend.entidades.Pregunta;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

@Repository
@Transactional
public class PreguntaDAOImpl implements PreguntaDAO {

    @PersistenceContext
    private EntityManager em;

    @Override
    public void guardar(Pregunta p) {
        List<PonderacionPregunta> ponderaciones = new ArrayList<>(p.getPonderaciones());
        p.getPonderaciones().clear();
        em.persist(p);
        em.flush(); // Genera id_pregunta antes de insertar la PK compuesta de ponderaciones

        for (PonderacionPregunta pp : ponderaciones) {
            pp.setPregunta(p);
            p.getPonderaciones().add(pp);
            em.persist(pp);
        }
    }

    @Override
    public void actualizar(Pregunta p) {
        em.merge(p);
    }

    @Override
    public void desactivar(Long idPregunta) {
        Pregunta p = em.find(Pregunta.class, idPregunta);
        if (p != null) {
            p.setActivo(false);
            em.merge(p);
        }
    }

    @Override
    public Pregunta buscarPorId(Long idPregunta) {
        return em.find(Pregunta.class, idPregunta);
    }

    @Override
    public List<Pregunta> buscarPorFactor(String codigoFactor) {
        return em.createQuery(
                        "SELECT p FROM Pregunta p WHERE p.activo = true "
                                + "AND p.factor.codigo = :codigoFactor "
                                + "ORDER BY p.idPregunta ASC",
                        Pregunta.class)
                .setParameter("codigoFactor", codigoFactor)
                .getResultList();
    }

    @Override
    public List<Pregunta> buscar(String competencia, String factor, String nombre) {
        String comp = sinTildes(competencia);
        String fact = sinTildes(factor);
        String nomb = sinTildes(nombre);

        String sql = "SELECT p.* FROM pregunta p "
                + "JOIN factor f ON f.codigo = p.codigo_factor "
                + "JOIN competencia c ON c.codigo = f.codigo_competencia "
                + "WHERE p.activo = true "
                + "AND (:comp = '' OR translate(lower(c.nombre), 'áéíóúüñ', 'aeiouun') LIKE :compLike OR lower(c.codigo) LIKE :compLike) "
                + "AND (:fact = '' OR translate(lower(f.nombre), 'áéíóúüñ', 'aeiouun') LIKE :factLike OR lower(f.codigo) LIKE :factLike) "
                + "AND (:nomb = '' OR translate(lower(p.nombre), 'áéíóúüñ', 'aeiouun') LIKE :nombLike) "
                + "ORDER BY c.nombre ASC, f.nombre ASC, p.nombre ASC";

        return em.createNativeQuery(sql, Pregunta.class)
                .setParameter("comp", comp)
                .setParameter("compLike", "%" + comp + "%")
                .setParameter("fact", fact)
                .setParameter("factLike", "%" + fact + "%")
                .setParameter("nomb", nomb)
                .setParameter("nombLike", "%" + nomb + "%")
                .getResultList();
    }

    private String sinTildes(String texto) {
        if (texto == null) {
            return "";
        }
        String normalizado = Normalizer.normalize(texto.trim().toLowerCase(), Normalizer.Form.NFD);
        return normalizado.replaceAll("\\p{InCombiningDiacriticalMarks}+", "");
    }
}