"use client";

import { Fragment, useEffect, useState } from "react";
import { api, descargarDocumento, qs } from "@/lib/api";
import type { Documento, OrdenMerito, Puesto } from "@/lib/types";
import { ErrorAlert } from "@/components/Alert";
import { Cargando } from "@/components/Cargando";
import { numero } from "@/lib/format";

export default function OrdenMeritoPagina() {
  const [puestos, setPuestos] = useState<Puesto[]>([]);
  const [codigo, setCodigo] = useState("");
  const [errorCampo, setErrorCampo] = useState("");
  const [orden, setOrden] = useState<OrdenMerito | null>(null);
  const [cargando, setCargando] = useState(false);
  const [error, setError] = useState<unknown>(null);
  const [abierto, setAbierto] = useState<number | null>(null);

  useEffect(() => { api.get<Puesto[]>("/api/puestos").then(setPuestos).catch(setError); }, []);

  async function emitir(ev: React.FormEvent) {
    ev.preventDefault();
    setError(null);
    setOrden(null);
    if (!codigo) {
      setErrorCampo("Seleccioná un puesto.");
      return;
    }
    setErrorCampo("");
    setCargando(true);
    try {
      setOrden(await api.get<OrdenMerito>(`/api/reportes/orden-merito${qs({ codigoPuesto: codigo })}`));
    } catch (e) {
      setError(e);
    } finally {
      setCargando(false);
    }
  }

  async function descargar(formato: "CSV" | "HTML") {
    try {
      const doc = await api.post<Documento>("/api/reportes/orden-merito", { codigoPuesto: codigo, formato });
      descargarDocumento(doc);
    } catch (e) {
      setError(e);
    }
  }

  return (
    <>
      <h1>Orden de mérito</h1>
      <p className="sub">Ranking por puntaje total de los candidatos evaluados para el puesto.</p>
      <ErrorAlert error={error} />

      <form className="card no-print" onSubmit={emitir} noValidate>
        <div className="row" style={{ alignItems: "flex-end" }}>
          <label className="campo" style={{ margin: 0, minWidth: 300 }}>
            Puesto
            <select value={codigo} className={errorCampo ? "invalido" : ""} onChange={(e) => setCodigo(e.target.value)}>
              <option value="">Seleccionar...</option>
              {puestos.map((p) => <option key={p.codigo} value={p.codigo}>{p.nombre} ({p.empresa})</option>)}
            </select>
            {errorCampo && <div className="error-campo" role="alert">{errorCampo}</div>}
          </label>
          <button type="submit" disabled={cargando}>{cargando ? "Calculando..." : "Emitir orden de mérito"}</button>
        </div>
      </form>

      {cargando && <Cargando texto="Calculando orden de mérito..." />}

      {orden && (
        <div className="card">
          <div className="row between">
            <div>
              <h2 style={{ margin: 0 }}>{orden.nombrePuesto} · {orden.nombreEmpresa}</h2>
              <p className="sub" style={{ margin: 0 }}>{orden.totalEvaluados} evaluados · {orden.totalAprobados} aprobados</p>
            </div>
            <div className="row no-print">
              <button className="secundario" onClick={() => descargar("CSV")}>Descargar CSV</button>
              <button className="secundario" onClick={() => descargar("HTML")}>Descargar HTML</button>
              <button className="secundario" onClick={() => window.print()}>Imprimir</button>
            </div>
          </div>

          {orden.ranking.length === 0 ? (
            <p className="vacio">Todavía no hay candidatos con el cuestionario completo para este puesto.</p>
          ) : (
            <div className="tabla-scroll" style={{ marginTop: "1rem" }}>
              <table>
                <thead><tr><th>#</th><th>Candidato</th><th>Documento</th><th>Puntaje</th><th>Resultado</th><th className="no-print" /></tr></thead>
                <tbody>
                  {orden.ranking.map((r) => (
                    <Fragment key={r.posicion}>
                      <tr>
                        <td><strong>{r.posicion}</strong></td>
                        <td>{r.apellido}, {r.nombre}<div className="sub" style={{ margin: 0 }}>{r.email}</div></td>
                        <td>{r.tipoDocumento} {r.nroDocumento}</td>
                        <td><strong>{numero(r.puntajeTotal)}</strong></td>
                        <td><span className={`badge ${r.aprobado ? "ok" : "no"}`}>{r.aprobado ? "Aprobado" : "No aprobado"}</span></td>
                        <td className="no-print"><button className="secundario chico" onClick={() => setAbierto(abierto === r.posicion ? null : r.posicion)}>{abierto === r.posicion ? "Ocultar" : "Detalle"}</button></td>
                      </tr>
                      {abierto === r.posicion && (
                        <tr>
                          <td />
                          <td colSpan={5}>
                            {r.detalleCompetencias.map((d) => (
                              <div key={d.codigo}>
                                {d.nombre}: <strong>{numero(d.puntaje)}</strong> (mínimo {numero(d.puntajeMinimo)}){" "}
                                <span className={`badge ${d.puntajeMinimo === null || d.puntaje >= d.puntajeMinimo ? "ok" : "no"}`}>{d.puntajeMinimo === null || d.puntaje >= d.puntajeMinimo ? "cumple" : "no cumple"}</span>
                              </div>
                            ))}
                          </td>
                        </tr>
                      )}
                    </Fragment>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </div>
      )}
    </>
  );
}
