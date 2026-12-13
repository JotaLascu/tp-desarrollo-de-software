"use client";

import { useCallback, useEffect, useState } from "react";
import { api, qs } from "@/lib/api";
import { leerSesion } from "@/lib/session";
import type { Competencia, Factor } from "@/lib/types";
import { Alert, ErrorAlert } from "@/components/Alert";
import { Campo } from "@/components/Campo";
import { Cargando } from "@/components/Cargando";
import { ConfirmDialog } from "@/components/ConfirmDialog";

interface FormFactor {
  codigo: string;
  nombre: string;
  descripcion: string;
  numeroOrden: string;
  codigoCompetencia: string;
}

const VACIO: FormFactor = { codigo: "", nombre: "", descripcion: "", numeroOrden: "1", codigoCompetencia: "" };

export default function Factores() {
  const [lista, setLista] = useState<Factor[] | null>(null);
  const [competencias, setCompetencias] = useState<Competencia[]>([]);
  const [filtroComp, setFiltroComp] = useState("");
  const [form, setForm] = useState<FormFactor | null>(null);
  const [editando, setEditando] = useState(false);
  const [errores, setErrores] = useState<Record<string, string>>({});
  const [error, setError] = useState<unknown>(null);
  const [exito, setExito] = useState("");
  const [guardando, setGuardando] = useState(false);
  const [aBorrar, setABorrar] = useState<Factor | null>(null);
  const [borrando, setBorrando] = useState(false);
  const [creado, setCreado] = useState<string | null>(null);
  const [ocupados, setOcupados] = useState<number[]>([]);

  const cargar = useCallback(async (competencia: string) => {
    try {
      setLista(await api.get<Factor[]>(`/api/factores${qs({ competencia })}`));
    } catch (e) {
      setError(e);
      setLista([]);
    }
  }, []);

  useEffect(() => {
    cargar("");
    api.get<Competencia[]>("/api/competencias").then(setCompetencias).catch(setError);
  }, [cargar]);

  const nombreCompetencia = (cod: string) => competencias.find((c) => c.codigo === cod)?.nombre ?? cod;

  function validar(f: FormFactor): boolean {
    const e: Record<string, string> = {};
    if (!editando) {
      if (!f.codigo.trim()) e.codigo = "Ingresá el código.";
      else if (f.codigo.trim().length > 50) e.codigo = "Máximo 50 caracteres.";
      if (!f.codigoCompetencia) e.codigoCompetencia = "Seleccioná la competencia.";
    }
    if (!f.nombre.trim()) e.nombre = "Ingresá el nombre.";
    else if (f.nombre.trim().length > 150) e.nombre = "Máximo 150 caracteres.";
    const orden = Number(f.numeroOrden);
    if (!f.numeroOrden.trim() || !Number.isInteger(orden) || orden <= 0) e.numeroOrden = "Ingresá un entero positivo.";
    if (f.descripcion.length > 500) e.descripcion = "Máximo 500 caracteres.";
    setErrores(e);
    return Object.keys(e).length === 0;
  }

  async function guardar(ev: React.FormEvent) {
    ev.preventDefault();
    if (!form) return;
    setError(null);
    setExito("");
    if (!validar(form)) return;
    setGuardando(true);
    const cuerpo = { ...form, codigo: form.codigo.trim(), numeroOrden: Number(form.numeroOrden) };
    try {
      if (editando) {
        await api.put(`/api/factores/${encodeURIComponent(form.codigo)}`, cuerpo);
        setExito(`Factor ${form.codigo} actualizado correctamente.`);
      } else {
        await api.post("/api/factores", cuerpo);
        setCreado(cuerpo.nombre.trim().toUpperCase());
        setForm(null);
        await cargar(filtroComp);
        return;
      }
      setForm(null);
      await cargar(filtroComp);
    } catch (e) {
      setError(e);
    } finally {
      setGuardando(false);
    }
  }

  async function darDeBaja() {
    if (!aBorrar) return;
    setBorrando(true);
    setError(null);
    setExito("");
    try {
      await api.del(`/api/factores/${encodeURIComponent(aBorrar.codigo)}${qs({ idUsuario: leerSesion()?.usuario })}`);
      setExito(`Factor ${aBorrar.codigo} dado de baja.`);
      await cargar(filtroComp);
    } catch (e) {
      setError(e);
    } finally {
      setABorrar(null);
      setBorrando(false);
    }
  }

  async function elegirCompetencia(cod: string) {
    setForm((f) => (f ? { ...f, codigoCompetencia: cod } : f));
    if (!cod) { setOcupados([]); return; }
    try {
      const fs = await api.get<Factor[]>(`/api/factores${qs({ competencia: cod })}`);
      const usados = fs.filter((x) => x.codigoCompetencia === cod).map((x) => x.numeroOrden ?? 0).sort((a, b) => a - b);
      setOcupados(usados);
      setForm((f) => (f ? { ...f, numeroOrden: String(Math.max(0, ...usados) + 1) } : f));
    } catch (e) {
      setError(e);
    }
  }

  return (
    <>
      <div className="row between">
        <div>
          <h1>Factores</h1>
          <p className="sub">Administración de factores asociados a cada competencia.</p>
        </div>
        <button onClick={() => { setForm({ ...VACIO }); setEditando(false); setErrores({}); setError(null); setExito(""); setOcupados([]); }}>+ Nuevo factor</button>
      </div>

      {exito && <Alert tipo="ok" mensaje={exito} />}
      <ErrorAlert error={error} />

      {creado && (
          <div className="card">
            <p>El factor <strong>{creado}</strong> se ha creado correctamente. ¿Desea cargar otro?</p>
            <div className="row">
              <button type="button" onClick={() => { setCreado(null); setForm({ ...VACIO }); setEditando(false); setErrores({}); setOcupados([]); }}>Sí</button>
              <button type="button" className="secundario" onClick={() => setCreado(null)}>No</button>
            </div>
          </div>
      )}

      {form && (
        <form className="card" onSubmit={guardar} noValidate>
          <h2>{editando ? `Modificar ${form.codigo}` : "Nuevo factor"}</h2>
          <div className="grid cols-2">
            <Campo etiqueta="Competencia" error={errores.codigoCompetencia}>
              <select value={form.codigoCompetencia} disabled={editando} className={errores.codigoCompetencia ? "invalido" : ""} onChange={(e) => elegirCompetencia(e.target.value)}>
                <option value="">Seleccionar...</option>
                {competencias.map((c) => <option key={c.codigo} value={c.codigo}>{c.nombre}</option>)}
              </select>
            </Campo>
            <Campo etiqueta="Código" error={errores.codigo}>
              <input type="text" value={form.codigo} disabled={editando} className={errores.codigo ? "invalido" : ""} onChange={(e) => setForm({ ...form, codigo: e.target.value.toUpperCase() })} />
            </Campo>
            <Campo etiqueta="Nombre" error={errores.nombre}>
              <input type="text" value={form.nombre} className={errores.nombre ? "invalido" : ""} onChange={(e) => setForm({ ...form, nombre: e.target.value.toUpperCase() })} />
            </Campo>
            <Campo etiqueta="Número de orden" error={errores.numeroOrden} ayuda={ocupados.length ? `Ya ocupados: ${ocupados.join(", ")}` : undefined}>
              <input type="number" min={1} value={form.numeroOrden} className={errores.numeroOrden ? "invalido" : ""} onChange={(e) => setForm({ ...form, numeroOrden: e.target.value })} />
            </Campo>
          </div>
          <Campo etiqueta="Descripción" error={errores.descripcion}>
            <textarea value={form.descripcion} onChange={(e) => setForm({ ...form, descripcion: e.target.value })} />
          </Campo>
          <div className="row">
            <button type="submit" disabled={guardando}>{guardando ? "Guardando..." : "Aceptar"}</button>
            <button type="button" className="secundario" onClick={() => setForm(null)}>Cancelar</button>
          </div>
        </form>
      )}

      <div className="card">
        <div className="row">
          <select value={filtroComp} onChange={(e) => { setFiltroComp(e.target.value); setLista(null); cargar(e.target.value); }} style={{ maxWidth: 320 }} aria-label="Filtrar por competencia">
            <option value="">Todas las competencias</option>
            {competencias.map((c) => <option key={c.codigo} value={c.codigo}>{c.nombre}</option>)}
          </select>
        </div>
        {lista === null ? <Cargando /> : lista.length === 0 ? (
          <p className="vacio">No hay factores para mostrar.</p>
        ) : (
          <div className="tabla-scroll">
            <table>
              <thead><tr><th>Código</th><th>Nombre</th><th>Competencia</th><th>Orden</th><th /></tr></thead>
              <tbody>
                {lista.map((f) => (
                  <tr key={f.codigo}>
                    <td className="clave">{f.codigo}</td>
                    <td>{f.nombre}</td>
                    <td>{nombreCompetencia(f.codigoCompetencia)}</td>
                    <td>{f.numeroOrden}</td>
                    <td>
                      <div className="row">
                        <button className="secundario chico" onClick={() => { setForm({ codigo: f.codigo, nombre: f.nombre, descripcion: f.descripcion ?? "", numeroOrden: String(f.numeroOrden ?? ""), codigoCompetencia: f.codigoCompetencia }); setEditando(true); setErrores({}); setError(null); setExito(""); window.scrollTo({ top: 0, behavior: "smooth" }); }}>Editar</button>
                        <button className="peligro chico" onClick={() => setABorrar(f)}>Baja</button>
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
        <ConfirmDialog titulo="Dar de baja factor" mensaje={`¿Confirmás la baja del factor "${aBorrar.nombre}"?`} confirmar="Dar de baja" procesando={borrando} onConfirmar={darDeBaja} onCancelar={() => setABorrar(null)} />
      )}
    </>
  );
}
