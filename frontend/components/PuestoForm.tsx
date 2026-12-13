"use client";

import { useEffect, useState } from "react";
import { useRouter } from "next/navigation";
import { api } from "@/lib/api";
import type { Competencia, Puesto } from "@/lib/types";
import { ErrorAlert } from "./Alert";
import { Campo } from "./Campo";
import { Cargando } from "./Cargando";

interface FilaCompetencia {
  codigoCompetencia: string;
  puntajeMinimo: string;
}

export function PuestoForm({ codigo }: { codigo?: string }) {
  const router = useRouter();
  const editando = Boolean(codigo);
  const [empresas, setEmpresas] = useState<string[]>([]);
  const [competencias, setCompetencias] = useState<Competencia[]>([]);
  const [cargando, setCargando] = useState(true);
  const [cod, setCod] = useState("");
  const [nombre, setNombre] = useState("");
  const [descripcion, setDescripcion] = useState("");
  const [empresa, setEmpresa] = useState("");
  const [filas, setFilas] = useState<FilaCompetencia[]>([{ codigoCompetencia: "", puntajeMinimo: "" }]);
  const [errores, setErrores] = useState<Record<string, string>>({});
  const [error, setError] = useState<unknown>(null);
  const [guardando, setGuardando] = useState(false);
  const [creado, setCreado] = useState<string | null>(null);

  function limpiar() {
    setCod(""); setNombre(""); setDescripcion(""); setEmpresa("");
    setFilas([{ codigoCompetencia: "", puntajeMinimo: "" }]);
    setErrores({}); setError(null); setCreado(null);
  }

  useEffect(() => {
    async function cargar() {
      try {
        const [emp, comp] = await Promise.all([
          api.get<string[]>("/api/puestos/empresas"),
          api.get<Competencia[]>("/api/competencias"),
        ]);
        setEmpresas(emp);
        setCompetencias(comp);
        if (codigo) {
          const p = await api.get<Puesto>(`/api/puestos/${encodeURIComponent(codigo)}`);
          setCod(p.codigo);
          setNombre(p.nombre);
          setDescripcion(p.descripcion ?? "");
          setEmpresa(p.empresa);
          setFilas(p.caracteristicas.map((c) => ({ codigoCompetencia: c.codigoCompetencia, puntajeMinimo: String(c.puntajeMinimo ?? "") })));
        }
      } catch (e) {
        setError(e);
      } finally {
        setCargando(false);
      }
    }
    cargar();
  }, [codigo]);

  function validar(): boolean {
    const e: Record<string, string> = {};
    if (!editando) {
      if (!cod.trim()) e.codigo = "Ingresá el código.";
      else if (cod.trim().length > 50) e.codigo = "Máximo 50 caracteres.";
    }
    if (!nombre.trim()) e.nombre = "Ingresá el nombre.";
    else if (nombre.trim().length > 150) e.nombre = "Máximo 150 caracteres.";
    if (descripcion.length > 500) e.descripcion = "Máximo 500 caracteres.";
    if (!empresa) e.empresa = "Seleccioná la empresa.";
    const usadas = new Set<string>();
    filas.forEach((f, i) => {
      if (!f.codigoCompetencia) e[`comp${i}`] = "Seleccioná la competencia.";
      else if (usadas.has(f.codigoCompetencia)) e[`comp${i}`] = "Competencia repetida.";
      usadas.add(f.codigoCompetencia);
      const n = Number(f.puntajeMinimo);
      if (f.puntajeMinimo.trim() === "" || Number.isNaN(n) || n < 0 || n > 10) e[`pun${i}`] = "Entre 0 y 10.";
    });
    if (filas.length === 0) e.filas = "Agregá al menos una competencia requerida.";
    setErrores(e);
    return Object.keys(e).length === 0;
  }

  async function guardar(ev: React.FormEvent) {
    ev.preventDefault();
    setError(null);
    if (!validar()) return;
    const cuerpo: Puesto = {
      codigo: cod.trim(),
      nombre: nombre.trim(),
      descripcion: descripcion.trim(),
      empresa,
      caracteristicas: filas.map((f) => ({ codigoCompetencia: f.codigoCompetencia, puntajeMinimo: Number(f.puntajeMinimo) })),
    };
    setGuardando(true);
    try {
      if (editando) {
        await api.put(`/api/puestos/${encodeURIComponent(codigo!)}`, cuerpo);
        router.push(`/puestos?ok=${encodeURIComponent(`Puesto ${codigo} actualizado correctamente.`)}`);
      } else {
        await api.post("/api/puestos", cuerpo);
        setCreado(cuerpo.nombre.toUpperCase());
    }
    } catch (e) {
      setError(e);
      window.scrollTo({ top: 0, behavior: "smooth" });
    } finally {
      setGuardando(false);
    }
  }

  if (cargando) return <Cargando />;

  if (creado) {
    return (
        <div className="card narrow">
          <h1>Puesto creado</h1>
          <p>El puesto <strong>{creado}</strong> se ha creado correctamente. ¿Desea cargar otro?</p>
          <div className="row">
            <button type="button" onClick={limpiar}>Sí</button>
            <button type="button" className="secundario"
                    onClick={() => router.push(`/puestos?ok=${encodeURIComponent(`Puesto ${creado} creado correctamente.`)}`)}>
              No
            </button>
          </div>
        </div>
    );
  }

  return (
    <>
      <h1>{editando ? `Modificar puesto ${codigo}` : "Nuevo puesto"}</h1>
      <p className="sub">Definí el puesto y las competencias con su puntaje mínimo requerido (0 a 10).</p>
      <ErrorAlert error={error} />
      <form className="card" onSubmit={guardar} noValidate>
        <div className="grid cols-2">
          <Campo etiqueta="Código" error={errores.codigo}>
            <input type="text" value={cod} disabled={editando} className={errores.codigo ? "invalido" : ""} onChange={(e) => setCod(e.target.value.toUpperCase())} />
          </Campo>
          <Campo etiqueta="Nombre" error={errores.nombre}>
            <input type="text" value={nombre} className={errores.nombre ? "invalido" : ""} onChange={(e) => setNombre(e.target.value.toUpperCase())} />
          </Campo>
          <Campo etiqueta="Empresa" error={errores.empresa}>
            <select value={empresa} className={errores.empresa ? "invalido" : ""} onChange={(e) => setEmpresa(e.target.value)}>
              <option value="">Seleccionar...</option>
              {empresas.map((n) => <option key={n} value={n}>{n}</option>)}
            </select>
          </Campo>
        </div>
        <Campo etiqueta="Descripción" error={errores.descripcion}>
          <textarea value={descripcion} onChange={(e) => setDescripcion(e.target.value)} />
        </Campo>

        <h2>Competencias requeridas</h2>
        {errores.filas && <div className="error-campo">{errores.filas}</div>}
        {filas.map((f, i) => (
          <div key={i} className="grid cols-2" style={{ gridTemplateColumns: "2fr 1fr auto", alignItems: "start" }}>
            <Campo etiqueta={i === 0 ? "Competencia" : ""} error={errores[`comp${i}`]}>
              <select value={f.codigoCompetencia} className={errores[`comp${i}`] ? "invalido" : ""} onChange={(e) => setFilas(filas.map((x, j) => (j === i ? { ...x, codigoCompetencia: e.target.value } : x)))} aria-label={`Competencia ${i + 1}`}>
                <option value="">Seleccionar...</option>
                {competencias.map((c) => <option key={c.codigo} value={c.codigo}>{c.nombre}</option>)}
              </select>
            </Campo>
            <Campo etiqueta={i === 0 ? "Puntaje mínimo" : ""} error={errores[`pun${i}`]}>
              <input type="number" min={0} max={10} step="0.1" value={f.puntajeMinimo} className={errores[`pun${i}`] ? "invalido" : ""} onChange={(e) => setFilas(filas.map((x, j) => (j === i ? { ...x, puntajeMinimo: e.target.value } : x)))} aria-label={`Puntaje mínimo ${i + 1}`} />
            </Campo>
            <div style={{ paddingTop: i === 0 ? "1.6rem" : "0.25rem" }}>
              <button type="button" className="secundario chico" disabled={filas.length === 1} onClick={() => setFilas(filas.filter((_, j) => j !== i))}>Quitar</button>
            </div>
          </div>
        ))}
        <button type="button" className="secundario" onClick={() => setFilas([...filas, { codigoCompetencia: "", puntajeMinimo: "" }])}>+ Agregar competencia</button>

        <div className="row" style={{ marginTop: "1.25rem" }}>
          <button type="submit" disabled={guardando}>{guardando ? "Guardando..." : "Aceptar"}</button>
          <button type="button" className="secundario" onClick={() => router.push("/puestos")}>Cancelar</button>
        </div>
      </form>
    </>
  );
}
