"use client";

import { Fragment, useEffect, useState } from "react";
import { api, descargarDocumento, qs } from "@/lib/api";
import type { Documento, Evaluacion, OrdenMerito, OrdenMeritoItem, Puesto } from "@/lib/types";
import { Alert, ErrorAlert } from "@/components/Alert";
import { Cargando } from "@/components/Cargando";
import { fechaHora, numero } from "@/lib/format";

const ESTADOS: Record<string, string> = {
  EN_PROCESO: "En proceso",
  ACTIVO: "Activos (todavía no iniciaron)",
  INCOMPLETO: "Incompletos",
  SIN_CONTESTAR: "Sin contestar",
};

const fecha = (iso?: string | null) => (iso ? fechaHora(iso) : "-");

export default function OrdenMeritoPagina() {
  const [puestos, setPuestos] = useState<Puesto[]>([]);
  const [codigo, setCodigo] = useState("");
  const [evaluaciones, setEvaluaciones] = useState<Evaluacion[]>([]);
  const [idEval, setIdEval] = useState(""); // "" = TODAS
  const [errorCampo, setErrorCampo] = useState("");
  const [orden, setOrden] = useState<OrdenMerito | null>(null);
  const [cargando, setCargando] = useState(false);
  const [error, setError] = useState<unknown>(null);
  const [abierto, setAbierto] = useState<string | null>(null);

  useEffect(() => { api.get<Puesto[]>("/api/puestos").then(setPuestos).catch(setError); }, []);

  async function elegirPuesto(cod: string) {
    setCodigo(cod);
    setIdEval("");
    setOrden(null);
    setEvaluaciones([]);
    if (!cod) return;
    try {
      setEvaluaciones(await api.get<Evaluacion[]>(`/api/evaluaciones${qs({ codigoPuesto: cod })}`));
    } catch (e) {
      setError(e);
    }
  }

  async function emitir(ev: React.FormEvent) {
    ev.preventDefault();
    setError(null);
    setOrden(null);
    if (!codigo) {
      setErrorCampo("Seleccioná un puesto.");
      return;
    }
    if (evaluaciones.length === 0) {
      setErrorCampo("");
      return; // se informa con el aviso del puesto sin evaluaciones
    }
    setErrorCampo("");
    setCargando(true);
    try {
      setOrden(await api.get<OrdenMerito>(`/api/reportes/orden-merito${qs({ codigoPuesto: codigo, idsEvaluaciones: idEval })}`));
    } catch (e) {
      setError(e);
    } finally {
      setCargando(false);
    }
  }

  async function descargar(formato: "CSV" | "HTML") {
    try {
      const doc = await api.post<Documento>("/api/reportes/orden-merito", {
        codigoPuesto: codigo,
        formato,
        idsEvaluaciones: idEval ? [Number(idEval)] : undefined,
      });
      descargarDocumento(doc);
    } catch (e) {
      setError(e);
    }
  }

  const aprobados = orden ? orden.ranking.filter((r) => r.aprobado) : [];
  const completosSinMinimo = orden ? orden.ranking.filter((r) => !r.aprobado) : [];
  const otrosPorEstado = (estado: string): OrdenMeritoItem[] => (orden ? orden.otros.filter((o) => o.estadoCuestionario === estado) : []);

  function fila(r: OrdenMeritoItem, clave: string, numeracion: number | null, completo: boolean) {
    return (
      <Fragment key={clave}>
        <tr>
          <td>{numeracion !== null ? <strong>{numeracion}</strong> : ""}</td>
          <td>{r.apellido}, {r.nombre}<div className="sub" style={{ margin: 0 }}>{r.email}</div></td>
          <td>{r.tipoDocumento} {r.nroDocumento}</td>
          {completo && <td><strong>{numero(r.puntajeTotal)}</strong></td>}
          <td>{fecha(r.fechaInicio)}</td>
          <td>{completo ? fecha(r.fechaFin) : fecha(r.ultimoIngreso)}</td>
          <td>{r.cantidadAccesos ?? "-"}</td>
          {completo && <td className="no-print"><button type="button" className="secundario chico" onClick={() => setAbierto(abierto === clave ? null : clave)}>{abierto === clave ? "Ocultar" : "Detalle"}</button></td>}
        </tr>
        {completo && abierto === clave && (
          <tr>
            <td />
            <td colSpan={6}>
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
    );
  }

  function tabla(items: OrdenMeritoItem[], prefijo: string, numerar: boolean, completo: boolean) {
    return (
      <div className="tabla-scroll" style={{ marginTop: ".5rem" }}>
        <table>
          <thead>
            <tr>
              <th>{numerar ? "#" : ""}</th><th>Candidato</th><th>Documento</th>
              {completo && <th>Puntaje</th>}
              <th>Fecha inicio</th><th>{completo ? "Fecha fin" : "Último ingreso"}</th><th>Accesos</th>
              {completo && <th className="no-print" />}
            </tr>
          </thead>
          <tbody>{items.map((r, i) => fila(r, `${prefijo}-${r.nroCandidato}`, numerar ? i + 1 : null, completo))}</tbody>
        </table>
      </div>
    );
  }

  return (
    <>
      <h1>Orden de mérito</h1>
      <p className="sub">Ranking por puntaje total de los candidatos que completaron el cuestionario, y estado del resto.</p>
      <ErrorAlert error={error} />

      <form className="card no-print" onSubmit={emitir} noValidate>
        <div className="row" style={{ alignItems: "flex-end" }}>
          <label className="campo" style={{ margin: 0, minWidth: 300 }}>
            Puesto
            <select value={codigo} className={errorCampo ? "invalido" : ""} onChange={(e) => elegirPuesto(e.target.value)}>
              <option value="">Seleccionar...</option>
              {puestos.map((p) => <option key={p.codigo} value={p.codigo}>{p.nombre} ({p.empresa})</option>)}
            </select>
            {errorCampo && <div className="error-campo" role="alert">{errorCampo}</div>}
          </label>
          <label className="campo" style={{ margin: 0, minWidth: 260 }}>
            Evaluación
            <select value={idEval} disabled={evaluaciones.length === 0} onChange={(e) => { setIdEval(e.target.value); setOrden(null); }}>
              <option value="">TODAS</option>
              {evaluaciones.map((e) => <option key={e.idEvaluacion} value={e.idEvaluacion}>#{e.idEvaluacion} · {fecha(e.fechaCreacion)} ({e.cantidadCuestionarios} cuestionarios)</option>)}
            </select>
          </label>
          <button type="submit" disabled={cargando}>{cargando ? "Calculando..." : "Emitir orden de mérito"}</button>
        </div>
        {codigo && evaluaciones.length === 0 && (
          <div style={{ marginTop: ".75rem" }}>
            <Alert tipo="warn" mensaje="El puesto seleccionado no tiene evaluaciones. Genere una evaluación para poder emitir el orden de mérito." />
          </div>
        )}
      </form>

      {cargando && <Cargando texto="Calculando orden de mérito..." />}

      {orden && (
        <div className="card">
          <div className="row between">
            <div>
              <h2 style={{ margin: 0 }}>{orden.nombrePuesto} · {orden.nombreEmpresa}</h2>
              <p className="sub" style={{ margin: 0 }}>
                {orden.totalEvaluados} completaron · {orden.totalAprobados} alcanzaron los puntajes mínimos · {orden.otros.length} sin completar
              </p>
            </div>
            <div className="row no-print">
              <button type="button" className="secundario" onClick={() => descargar("CSV")}>Descargar CSV</button>
              <button type="button" className="secundario" onClick={() => descargar("HTML")}>Descargar HTML</button>
              <button type="button" className="secundario" onClick={() => window.print()}>Imprimir</button>
            </div>
          </div>

          <h3 style={{ marginTop: "1.25rem" }}>Orden de mérito</h3>
          {aprobados.length === 0
            ? <p className="vacio">Ningún candidato con el cuestionario completo alcanzó los puntajes mínimos.</p>
            : tabla(aprobados, "a", true, true)}

          {completosSinMinimo.length > 0 && (
            <>
              <h3 style={{ marginTop: "1.25rem" }}>Completaron pero no alcanzaron los puntajes mínimos</h3>
              {tabla(completosSinMinimo, "n", false, true)}
            </>
          )}

          {Object.keys(ESTADOS).map((estado) => {
            const items = otrosPorEstado(estado);
            return items.length === 0 ? null : (
              <Fragment key={estado}>
                <h3 style={{ marginTop: "1.25rem" }}>{ESTADOS[estado]} ({items.length})</h3>
                {tabla(items, estado, false, false)}
              </Fragment>
            );
          })}
        </div>
      )}
    </>
  );
}
