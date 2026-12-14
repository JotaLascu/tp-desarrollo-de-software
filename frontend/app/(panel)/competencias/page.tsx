"use client";

import { useCallback, useEffect, useState } from "react";
import { api, qs } from "@/lib/api";
import { leerSesion } from "@/lib/session";
import type { Competencia } from "@/lib/types";
import { Alert, ErrorAlert } from "@/components/Alert";
import { Campo } from "@/components/Campo";
import { Cargando } from "@/components/Cargando";
import { ConfirmDialog } from "@/components/ConfirmDialog";

const VACIA: Competencia = { codigo: "", nombre: "", descripcion: "", tipoCompetencia: "TECNICA", tecnologia: "", comportamiento: "" };

export default function Competencias() {
  const [lista, setLista] = useState<Competencia[] | null>(null);
  const [filtro, setFiltro] = useState("");
  const [form, setForm] = useState<Competencia | null>(null);
  const [editando, setEditando] = useState(false);
  const [errores, setErrores] = useState<Record<string, string>>({});
  const [error, setError] = useState<unknown>(null);
  const [exito, setExito] = useState("");
  const [guardando, setGuardando] = useState(false);
  const [aBorrar, setABorrar] = useState<Competencia | null>(null);
  const [borrando, setBorrando] = useState(false);
  const [creada, setCreada] = useState<string | null>(null);

  const cargar = useCallback(async (nombre: string) => {
    try {
      setLista(await api.get<Competencia[]>(`/api/competencias${qs({ nombre })}`));
    } catch (e) {
      setError(e);
      setLista([]);
    }
  }, []);

  useEffect(() => { cargar(""); }, [cargar]);

  function validar(c: Competencia): boolean {
    const e: Record<string, string> = {};
    if (!editando) {
      if (!c.codigo.trim()) e.codigo = "Ingresá el código.";
      else if (c.codigo.trim().length > 50) e.codigo = "Máximo 50 caracteres.";
    }
    if (!c.nombre.trim()) e.nombre = "Ingresá el nombre.";
    else if (c.nombre.trim().length > 150) e.nombre = "Máximo 150 caracteres.";
    if ((c.descripcion ?? "").length > 500) e.descripcion = "Máximo 500 caracteres.";
    if (c.tipoCompetencia === "TECNICA" && !(c.tecnologia ?? "").trim()) e.tecnologia = "Ingresá la tecnología.";
    if (c.tipoCompetencia === "ACTITUDINAL" && !(c.comportamiento ?? "").trim()) e.comportamiento = "Ingresá el comportamiento.";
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
    try {
      if (editando) {
        await api.put(`/api/competencias/${encodeURIComponent(form.codigo)}`, form);
        setExito(`Competencia ${form.codigo} actualizada correctamente.`);
      } else {
        await api.post("/api/competencias", { ...form, codigo: form.codigo.trim() });
        setCreada(form.nombre.trim().toUpperCase());
        setForm(null);
        await cargar(filtro);
        return;
      }
      setForm(null);
      await cargar(filtro);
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
      await api.del(`/api/competencias/${encodeURIComponent(aBorrar.codigo)}${qs({ idUsuario: leerSesion()?.usuario })}`);
      setExito(`Competencia ${aBorrar.codigo} dada de baja.`);
      setABorrar(null);
      await cargar(filtro);
    } catch (e) {
      setError(e);
      setABorrar(null);
    } finally {
      setBorrando(false);
    }
  }

  return (
    <>
      <div className="row between">
        <div>
          <h1>Competencias</h1>
          <p className="sub">Alta y administración de competencias técnicas y actitudinales.</p>
        </div>
        <button onClick={() => { setForm({ ...VACIA }); setEditando(false); setErrores({}); setError(null); setExito(""); }}>+ Nueva competencia</button>
      </div>

      {exito && <Alert tipo="ok" mensaje={exito} />}
      <ErrorAlert error={error} />

      {creada && (
          <div className="card">
            <p>La competencia <strong>{creada}</strong> se ha creado correctamente. ¿Desea cargar otra?</p>
            <div className="row">
              <button type="button" onClick={() => { setCreada(null); setForm({ ...VACIA }); setEditando(false); setErrores({}); }}>Sí</button>
              <button type="button" className="secundario" onClick={() => setCreada(null)}>No</button>
            </div>
          </div>
      )}

      {form && (
        <form className="card" onSubmit={guardar} noValidate>
          <h2>{editando ? `Modificar ${form.codigo}` : "Nueva competencia"}</h2>
          <div className="grid cols-2">
            <Campo etiqueta="Código" error={errores.codigo}>
              <input type="text" value={form.codigo} disabled={editando} className={errores.codigo ? "invalido" : ""} onChange={(e) => setForm({ ...form, codigo: e.target.value.toUpperCase() })} />
            </Campo>
            <Campo etiqueta="Nombre" error={errores.nombre}>
              <input type="text" value={form.nombre} className={errores.nombre ? "invalido" : ""} onChange={(e) => setForm({ ...form, nombre: e.target.value.toUpperCase() })} />
            </Campo>
          </div>
          <Campo etiqueta="Descripción" error={errores.descripcion}>
            <textarea value={form.descripcion ?? ""} onChange={(e) => setForm({ ...form, descripcion: e.target.value })} />
          </Campo>
          <div className="grid cols-2">
            <Campo etiqueta="Tipo de competencia">
              <select value={form.tipoCompetencia} disabled={editando} onChange={(e) => setForm({ ...form, tipoCompetencia: e.target.value as Competencia["tipoCompetencia"] })}>
                <option value="TECNICA">Técnica</option>
                <option value="ACTITUDINAL">Actitudinal</option>
              </select>
            </Campo>
            {form.tipoCompetencia === "TECNICA" ? (
              <Campo etiqueta="Tecnología" error={errores.tecnologia}>
                <input type="text" value={form.tecnologia ?? ""} className={errores.tecnologia ? "invalido" : ""} onChange={(e) => setForm({ ...form, tecnologia: e.target.value })} />
              </Campo>
            ) : (
              <Campo etiqueta="Comportamiento" error={errores.comportamiento}>
                <input type="text" value={form.comportamiento ?? ""} className={errores.comportamiento ? "invalido" : ""} onChange={(e) => setForm({ ...form, comportamiento: e.target.value })} />
              </Campo>
            )}
          </div>
          <div className="row">
            <button type="submit" disabled={guardando}>{guardando ? "Guardando..." : "Aceptar"}</button>
            <button type="button" className="secundario" onClick={() => setForm(null)}>Cancelar</button>
          </div>
        </form>
      )}

      <div className="card">
        <form className="row" onSubmit={(e) => { e.preventDefault(); cargar(filtro); }}>
          <input type="text" placeholder="Buscar por nombre..." value={filtro} onChange={(e) => setFiltro(e.target.value)} style={{ maxWidth: 320 }} />
          <button type="submit" className="secundario">Buscar</button>
        </form>
        {lista === null ? <Cargando /> : lista.length === 0 ? (
          <p className="vacio">No hay competencias para mostrar.</p>
        ) : (
          <div className="tabla-scroll">
            <table>
              <thead><tr><th>Código</th><th>Nombre</th><th>Tipo</th><th>Detalle</th><th /></tr></thead>
              <tbody>
                {lista.map((c) => (
                  <tr key={c.codigo}>
                    <td className="clave">{c.codigo}</td>
                    <td>{c.nombre}</td>
                    <td><span className="badge info">{c.tipoCompetencia === "TECNICA" ? "Técnica" : "Actitudinal"}</span></td>
                    <td>{c.tipoCompetencia === "TECNICA" ? c.tecnologia : c.comportamiento}</td>
                    <td>
                      <div className="row">
                        <button className="secundario chico" onClick={() => { setForm({ ...c, descripcion: c.descripcion ?? "", tecnologia: c.tecnologia ?? "", comportamiento: c.comportamiento ?? "" }); setEditando(true); setErrores({}); setError(null); setExito(""); window.scrollTo({ top: 0, behavior: "smooth" }); }}>Editar</button>
                        <button className="peligro chico" onClick={() => setABorrar(c)}>Baja</button>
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
        <ConfirmDialog titulo="Dar de baja competencia" mensaje={`¿Confirmás la baja de la competencia "${aBorrar.nombre}"?`} confirmar="Dar de baja" procesando={borrando} onConfirmar={darDeBaja} onCancelar={() => setABorrar(null)} />
      )}
    </>
  );
}
