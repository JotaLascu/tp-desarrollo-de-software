"use client";

import Link from "next/link";
import { useCallback, useEffect, useState } from "react";
import { api, qs } from "@/lib/api";
import { leerSesion } from "@/lib/session";
import type { Competencia, Factor, Pregunta } from "@/lib/types";
import { Alert, ErrorAlert } from "@/components/Alert";
import { Cargando } from "@/components/Cargando";
import { ConfirmDialog } from "@/components/ConfirmDialog";

export default function Preguntas() {
  const [lista, setLista] = useState<Pregunta[] | null>(null);
  const [competencias, setCompetencias] = useState<Competencia[]>([]);
  const [factores, setFactores] = useState<Factor[]>([]);
  const [f, setF] = useState({ competencia: "", factor: "", nombre: "" });
  const [error, setError] = useState<unknown>(null);
  const [exito, setExito] = useState("");
  const [aBorrar, setABorrar] = useState<Pregunta | null>(null);
  const [borrando, setBorrando] = useState(false);

  const cargar = useCallback(async (filtro: { competencia: string; factor: string; nombre: string }) => {
    setLista(null);
    try {
      setLista(await api.get<Pregunta[]>(`/api/preguntas${qs(filtro)}`));
    } catch (e) {
      setError(e);
      setLista([]);
    }
  }, []);

  useEffect(() => {
    const ok = new URLSearchParams(window.location.search).get("ok");
    if (ok) setExito(ok);
    cargar({ competencia: "", factor: "", nombre: "" });
    Promise.all([api.get<Competencia[]>("/api/competencias"), api.get<Factor[]>("/api/factores")])
      .then(([c, fa]) => { setCompetencias(c); setFactores(fa); })
      .catch(setError);
  }, [cargar]);

  const nombreFactor = (cod: string) => factores.find((x) => x.codigo === cod)?.nombre ?? cod;
  const factoresFiltro = factores.filter((x) => !f.competencia || x.codigoCompetencia === f.competencia);

  async function eliminar() {
    if (!aBorrar?.idPregunta) return;
    setBorrando(true);
    setError(null);
    setExito("");
    try {
      await api.del(`/api/preguntas/${aBorrar.idPregunta}${qs({ idUsuario: leerSesion()?.usuario })}`);
      setExito(`Los datos de la pregunta "${aBorrar.nombre}" han sido eliminados del sistema.`);
      await cargar(f);
    } catch (e) {
      setError(e);
    } finally {
      setABorrar(null);
      setBorrando(false);
    }
  }

  return (
    <>
      <div className="row between">
        <div>
          <h1>Preguntas</h1>
          <p className="sub">Banco de preguntas organizado por competencia y factor.</p>
        </div>
        <Link href="/preguntas/nueva" className="btn">+ Nueva pregunta</Link>
      </div>

      {exito && <Alert tipo="ok" mensaje={exito} />}
      <ErrorAlert error={error} />

      <div className="card">
        <form className="row" onSubmit={(e) => { e.preventDefault(); setError(null); cargar(f); }}>
          <select value={f.competencia} onChange={(e) => setF({ ...f, competencia: e.target.value, factor: "" })} style={{ maxWidth: 240 }} aria-label="Competencia">
            <option value="">Todas las competencias</option>
            {competencias.map((c) => <option key={c.codigo} value={c.codigo}>{c.nombre}</option>)}
          </select>
          <select value={f.factor} onChange={(e) => setF({ ...f, factor: e.target.value })} style={{ maxWidth: 240 }} aria-label="Factor">
            <option value="">Todos los factores</option>
            {factoresFiltro.map((x) => <option key={x.codigo} value={x.codigo}>{x.nombre}</option>)}
          </select>
          <input type="text" placeholder="Nombre de la pregunta" value={f.nombre} onChange={(e) => setF({ ...f, nombre: e.target.value })} style={{ maxWidth: 240 }} aria-label="Nombre" />
          <button type="submit" className="secundario">Buscar</button>
        </form>

        {lista === null ? <Cargando /> : lista.length === 0 ? (
          <p className="vacio">No se encontraron preguntas con los filtros indicados.</p>
        ) : (
          <div className="tabla-scroll">
            <table>
              <thead><tr><th>Nombre</th><th>Pregunta</th><th>Factor</th><th /></tr></thead>
              <tbody>
                {lista.map((p) => (
                  <tr key={p.idPregunta}>
                    <td className="clave">{p.nombre}</td>
                    <td>{p.enunciado}</td>
                    <td>{nombreFactor(p.codigoFactor)}</td>
                    <td>
                      <div className="row">
                        <Link className="btn secundario chico" href={`/preguntas/${p.idPregunta}`}>Modificar</Link>
                        <button className="peligro chico" onClick={() => setABorrar(p)}>Eliminar</button>
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>

      {aBorrar && (
          <ConfirmDialog titulo="Eliminar pregunta" mensaje={`Los datos de la pregunta "${aBorrar.nombre}" serán eliminados del sistema.`} confirmar="Eliminar" procesando={borrando} onConfirmar={eliminar} onCancelar={() => setABorrar(null)} />
      )}
    </>
  );
}
