"use client";

import { useEffect, useState } from "react";
import { api, descargarDocumento } from "@/lib/api";
import { leerSesion } from "@/lib/session";
import type { Candidato, CandidatoCuestionario, Documento, Evaluacion, Puesto } from "@/lib/types";
import { Alert, ErrorAlert } from "@/components/Alert";
import { Cargando } from "@/components/Cargando";

export default function Evaluar() {
  const [puestos, setPuestos] = useState<Puesto[]>([]);
  const [candidatos, setCandidatos] = useState<Candidato[] | null>(null);
  const [codPuesto, setCodPuesto] = useState("");
  const [seleccion, setSeleccion] = useState<Set<string>>(new Set());
  const [busqueda, setBusqueda] = useState("");
  const [errores, setErrores] = useState<Record<string, string>>({});
  const [error, setError] = useState<unknown>(null);
  const [generando, setGenerando] = useState(false);
  const [generados, setGenerados] = useState<CandidatoCuestionario[] | null>(null);
  const [idEvaluacion, setIdEvaluacion] = useState<number | null>(null);
  const puestoSel = puestos.find((p) => p.codigo === codPuesto);
  const [exportando, setExportando] = useState(false);
  const [mensajeExportacion, setMensajeExportacion] = useState<string | null>(null);

  useEffect(() => {
    Promise.all([api.get<Puesto[]>("/api/puestos"), api.get<Candidato[]>("/api/candidatos")])
      .then(([p, c]) => { setPuestos(p); setCandidatos(c); })
      .catch((e) => { setError(e); setCandidatos([]); });
  }, []);

  const visibles = (candidatos ?? []).filter((c) => {
    const t = busqueda.trim().toLowerCase();
    return !t || `${c.apellido} ${c.nombre} ${c.nroCandidato} ${c.nroDocumento}`.toLowerCase().includes(t);
  });

  function alternar(nro: string) {
    const s = new Set(seleccion);
    if (s.has(nro)) s.delete(nro); else s.add(nro);
    setSeleccion(s);
  }

  async function generar() {
    setError(null);
    setGenerados(null);
    const e: Record<string, string> = {};
    if (!codPuesto) e.puesto = "Seleccioná un puesto.";
    if (seleccion.size === 0) e.candidatos = "Seleccioná al menos un candidato.";
    setErrores(e);
    if (Object.keys(e).length) return;
    setGenerando(true);
    try {
      const r = await api.post<CandidatoCuestionario[]>("/api/evaluaciones", {
        nrosCandidatos: Array.from(seleccion),
        codigoPuesto: codPuesto,
        idUsuarioConsultor: leerSesion()?.usuario,
      });
      setGenerados(r);
      setMensajeExportacion(null);
      setSeleccion(new Set());
      const evs = await api.get<Evaluacion[]>(`/api/evaluaciones?codigoPuesto=${encodeURIComponent(codPuesto)}`);
      setIdEvaluacion(evs.length ? Math.max(...evs.map((x) => x.idEvaluacion)) : null);
    } catch (err) {
      setError(err);
      window.scrollTo({ top: 0, behavior: "smooth" });
    } finally {
      setGenerando(false);
    }
  }

  async function descargarClaves() {
    if (idEvaluacion === null) return;
    setError(null);
    setMensajeExportacion(null);
    setExportando(true);
    try {
      const doc = await api.post<Documento>("/api/reportes/claves", { idsEvaluaciones: [idEvaluacion] });
      const res = await descargarDocumento(doc);
      if (res) {
        setMensajeExportacion(`Se guardó "${res.nombreArchivo}" ${res.detalleUbicacion}.`);
      }
    } catch (err) {
      setError(err);
    } finally {
      setExportando(false);
    }
  }

  return (
    <>
      <style>{`
        @media print {
        body * { visibility: hidden; }
        .imprimible, .imprimible * { visibility: visible; }
        .imprimible { position: absolute; left: 0; top: 0; width: 100%; border: none; box-shadow: none; }
        .no-imprimir { display: none !important; }
        }
      `}</style>
      <h1>Evaluar candidatos</h1>
      <p className="sub">Seleccioná el puesto y los candidatos para generar cuestionarios y claves de acceso únicas.</p>

      <ErrorAlert error={error} />

      {generados && (
        <div className="card imprimible">
          <div className="no-imprimir">
            <Alert tipo="ok" mensaje={`Se generaron ${generados.length} cuestionario(s). Entregá a cada candidato su clave de acceso.`} />
          </div>
          <h2>Claves de acceso: {puestos.find((p) => p.codigo === codPuesto)?.nombre}</h2>
          <div className="tabla-scroll">
            <table>
              <thead><tr><th>Candidato</th><th>Documento</th><th>Clave de acceso</th><th>Bloques</th></tr></thead>
              <tbody>
                {generados.map((g) => (
                  <tr key={g.idCuestionario}>
                    <td>{g.nombreCompleto}</td>
                    <td>{g.tipoDocumento} {g.nroDocumento}</td>
                    <td className="clave">{g.claveAcceso}</td>
                    <td>{g.bloquesTotales}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
          <div className="row no-imprimir" style={{ marginTop: "1rem" }}>
            <button onClick={descargarClaves} disabled={idEvaluacion === null || exportando}>
              {exportando ? "Exportando..." : "Descargar planilla de claves (CSV)"}
            </button>
            <button className="secundario" onClick={() => window.print()}>Imprimir</button>
          </div>
          {mensajeExportacion && (
            <div className="no-imprimir" style={{ marginTop: ".75rem" }}>
              <Alert tipo="ok" mensaje={mensajeExportacion} />
            </div>
          )}
        </div>
      )}

      <div className="card">
        <label className="campo" style={{ maxWidth: 420 }}>
          Puesto a evaluar
          <select value={codPuesto} className={errores.puesto ? "invalido" : ""} onChange={(e) => setCodPuesto(e.target.value)}>
            <option value="">Seleccionar...</option>
            {puestos.map((p) => <option key={p.codigo} value={p.codigo}>{p.nombre} ({p.empresa})</option>)}
          </select>
          {errores.puesto && <div className="error-campo" role="alert">{errores.puesto}</div>}
        </label>

        {puestoSel && (
          <div style={{ margin: ".5rem 0 1rem" }}>
            <strong>{puestoSel.nombre}</strong> — {puestoSel.empresa}
            <ul>
              {puestoSel.caracteristicas.map((c) => (
                <li key={c.codigoCompetencia}>{c.nombreCompetencia}: puntaje mínimo {c.puntajeMinimo}</li>
              ))}
            </ul>
          </div>
        )}

        <div className="row between">
          <h2 style={{ margin: 0 }}>Candidatos ({seleccion.size} seleccionados)</h2>
          <input type="text" placeholder="Filtrar..." value={busqueda} onChange={(e) => setBusqueda(e.target.value)} style={{ maxWidth: 240 }} aria-label="Filtrar candidatos" />
        </div>
        {errores.candidatos && <div className="error-campo" role="alert">{errores.candidatos}</div>}

        {candidatos === null ? <Cargando /> : visibles.length === 0 ? (
          <p className="vacio">No hay candidatos. Importalos desde la sección Candidatos.</p>
        ) : (
          <div className="tabla-scroll">
            <table>
              <thead>
                <tr>
                  <th style={{ width: 40 }}>
                    <input type="checkbox" aria-label="Seleccionar todos" checked={visibles.length > 0 && visibles.every((c) => seleccion.has(c.nroCandidato))} onChange={(e) => setSeleccion(e.target.checked ? new Set([...seleccion, ...visibles.map((c) => c.nroCandidato)]) : new Set([...seleccion].filter((n) => !visibles.some((c) => c.nroCandidato === n))))} />
                  </th>
                  <th>Nº</th><th>Apellido y nombre</th><th>Documento</th>
                </tr>
              </thead>
              <tbody>
                {visibles.map((c) => (
                  <tr
                    key={c.nroCandidato}
                    className={seleccion.has(c.nroCandidato) ? "seleccionada" : undefined}
                    style={{ cursor: "pointer" }}
                    onClick={() => alternar(c.nroCandidato)}
                  >
                    <td>
                      <input
                        type="checkbox"
                        aria-label={`Seleccionar ${c.apellido}`}
                        checked={seleccion.has(c.nroCandidato)}
                        onChange={() => alternar(c.nroCandidato)}
                        onClick={(e) => e.stopPropagation()}
                      />
                    </td>
                    <td>{c.nroCandidato}</td>
                    <td>{c.apellido}, {c.nombre}</td>
                    <td>{c.tipoDocumento} {c.nroDocumento}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}

        <div className="row" style={{ marginTop: "1rem" }}>
          <button onClick={generar} disabled={generando}>{generando ? "Generando..." : "Generar cuestionarios"}</button>
        </div>
      </div>
    </>
  );
}