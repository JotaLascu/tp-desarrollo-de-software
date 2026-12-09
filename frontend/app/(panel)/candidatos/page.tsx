"use client";

import { useCallback, useEffect, useRef, useState } from "react";
import { api, qs } from "@/lib/api";
import type { Candidato, ResultadoImportacion } from "@/lib/types";
import { Alert, ErrorAlert } from "@/components/Alert";
import { Cargando } from "@/components/Cargando";

const EJEMPLO =
  "nroCandidato;apellido;nombre;tipoDocumento;nroDocumento;fechaNacimiento;genero;nacionalidad;email;escolaridad\n" +
  "2001;Rossi;Camila;DNI;40123456;1999-04-12;M;Argentina;camila.rossi@example.com;Universitaria incompleta\n";

export default function Candidatos() {
  const [lista, setLista] = useState<Candidato[] | null>(null);
  const [f, setF] = useState({ apellido: "", nombre: "", nroCandidato: "" });
  const [archivo, setArchivo] = useState<File | null>(null);
  const [errorArchivo, setErrorArchivo] = useState("");
  const [resultado, setResultado] = useState<ResultadoImportacion | null>(null);
  const [error, setError] = useState<unknown>(null);
  const [importando, setImportando] = useState(false);
  const inputRef = useRef<HTMLInputElement>(null);

  const cargar = useCallback(async (filtro: typeof f) => {
    setLista(null);
    try {
      setLista(await api.get<Candidato[]>(`/api/candidatos${qs(filtro)}`));
    } catch (e) {
      setError(e);
      setLista([]);
    }
  }, []);

  useEffect(() => { cargar({ apellido: "", nombre: "", nroCandidato: "" }); }, [cargar]);

  async function importar(ev: React.FormEvent) {
    ev.preventDefault();
    setError(null);
    setResultado(null);
    if (!archivo) {
      setErrorArchivo("Seleccioná un archivo CSV.");
      return;
    }
    if (!archivo.name.toLowerCase().endsWith(".csv")) {
      setErrorArchivo("El archivo debe tener extensión .csv.");
      return;
    }
    setErrorArchivo("");
    setImportando(true);
    try {
      setResultado(await api.upload<ResultadoImportacion>("/api/candidatos/importar", "archivo", archivo));
      setArchivo(null);
      if (inputRef.current) inputRef.current.value = "";
      await cargar(f);
    } catch (e) {
      setError(e);
    } finally {
      setImportando(false);
    }
  }

  function descargarEjemplo() {
    const blob = new Blob(["\uFEFF" + EJEMPLO], { type: "text/csv;charset=utf-8" });
    const url = URL.createObjectURL(blob);
    const a = document.createElement("a");
    a.href = url;
    a.download = "candidatos_ejemplo.csv";
    a.click();
    URL.revokeObjectURL(url);
  }

  return (
    <>
      <h1>Candidatos</h1>
      <p className="sub">Importá postulantes desde un archivo CSV para sincronizar el padrón activo.</p>

      <ErrorAlert error={error} />
      {resultado && (
        <Alert
          tipo={resultado.filasRechazadas.length ? "warn" : "ok"}
          mensaje={`Importación finalizada: ${resultado.cantidadCreados} creados, ${resultado.cantidadActualizados} actualizados, ${resultado.cantidadEliminados} dados de baja.`}
          detalles={resultado.filasRechazadas}
        />
      )}

      <form className="card" onSubmit={importar} noValidate>
        <h2>Importar archivo</h2>
        <label className="campo">
          Archivo CSV <span className="hint">(UTF-8, separador coma o punto y coma, primera fila de encabezado)</span>
          <input ref={inputRef} type="file" accept=".csv,text/csv" className={errorArchivo ? "invalido" : ""} onChange={(e) => { setArchivo(e.target.files?.[0] ?? null); setErrorArchivo(""); }} />
          {errorArchivo && <div className="error-campo" role="alert">{errorArchivo}</div>}
        </label>
        <div className="row">
          <button type="submit" disabled={importando}>{importando ? "Importando..." : "Importar"}</button>
          <button type="button" className="secundario" onClick={descargarEjemplo}>Descargar CSV de ejemplo</button>
        </div>
      </form>

      <div className="card">
        <h2>Candidatos activos</h2>
        <form className="row" onSubmit={(e) => { e.preventDefault(); setError(null); cargar(f); }}>
          <input type="text" placeholder="Apellido" value={f.apellido} onChange={(e) => setF({ ...f, apellido: e.target.value })} style={{ maxWidth: 200 }} aria-label="Apellido" />
          <input type="text" placeholder="Nombre" value={f.nombre} onChange={(e) => setF({ ...f, nombre: e.target.value })} style={{ maxWidth: 200 }} aria-label="Nombre" />
          <input type="text" placeholder="Nº candidato" value={f.nroCandidato} onChange={(e) => setF({ ...f, nroCandidato: e.target.value })} style={{ maxWidth: 140 }} aria-label="Número de candidato" />
          <button type="submit" className="secundario">Buscar</button>
        </form>
        {lista === null ? <Cargando /> : lista.length === 0 ? (
          <p className="vacio">No hay candidatos para mostrar.</p>
        ) : (
          <div className="tabla-scroll">
            <table>
              <thead><tr><th>Nº</th><th>Apellido y nombre</th><th>Documento</th></tr></thead>
              <tbody>
                {lista.map((c) => (
                  <tr key={c.nroCandidato}>
                    <td>{c.nroCandidato}</td>
                    <td>{c.apellido}, {c.nombre}</td>
                    <td>{c.tipoDocumento} {c.nroDocumento}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>
    </>
  );
}
