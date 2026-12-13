"use client";

import { useCallback, useEffect, useState } from "react";
import { api, qs } from "@/lib/api";
import { leerSesion } from "@/lib/session";
import type { OpcionRespuesta } from "@/lib/types";
import { Alert, ErrorAlert } from "@/components/Alert";
import { Campo } from "@/components/Campo";
import { Cargando } from "@/components/Cargando";
import { ConfirmDialog } from "@/components/ConfirmDialog";

interface FormOpcion {
  idOpcionRespuesta?: number;
  nombre: string;
  descripcion: string;
  items: { descripcion: string }[];
}

const VACIO: FormOpcion = { nombre: "", descripcion: "", items: [{ descripcion: "" }, { descripcion: "" }] };

export default function OpcionesRespuesta() {
  const [lista, setLista] = useState<OpcionRespuesta[] | null>(null);
  const [filtro, setFiltro] = useState("");
  const [form, setForm] = useState<FormOpcion | null>(null);
  const [errores, setErrores] = useState<Record<string, string>>({});
  const [error, setError] = useState<unknown>(null);
  const [exito, setExito] = useState("");
  const [guardando, setGuardando] = useState(false);
  const [aBorrar, setABorrar] = useState<OpcionRespuesta | null>(null);
  const [borrando, setBorrando] = useState(false);
  const [creada, setCreada] = useState<string | null>(null);

  const cargar = useCallback(async (nombre: string) => {
    try {
      setLista(await api.get<OpcionRespuesta[]>(`/api/opciones-respuesta${qs({ nombre })}`));
    } catch (e) {
      setError(e);
      setLista([]);
    }
  }, []);

  useEffect(() => { cargar(""); }, [cargar]);

  function validar(f: FormOpcion): boolean {
    const e: Record<string, string> = {};
    if (!f.nombre.trim()) e.nombre = "Ingresá el nombre.";
    else if (f.nombre.trim().length > 150) e.nombre = "Máximo 150 caracteres.";
    if (f.items.length < 2) e.items = "Cargá al menos 2 ítems.";
    const vistos = new Set<string>();
    f.items.forEach((it, i) => {
      const d = it.descripcion.trim().toLowerCase();
      if (!d) e[`item${i}`] = "Ingresá la descripción.";
      else if (vistos.has(d)) e[`item${i}`] = "Descripción repetida.";
      else if (d.length > 255) e[`item${i}`] = "Máximo 255 caracteres.";
      vistos.add(d);
    });
    setErrores(e);
    return Object.keys(e).length === 0;
  }

  async function guardar(ev: React.FormEvent) {
    ev.preventDefault();
    if (!form) return;
    setError(null);
    setExito("");
    if (!validar(form)) return;
    const cuerpo: OpcionRespuesta = {
      nombre: form.nombre.trim(),
      descripcion: form.descripcion.trim(),
      opciones: form.items.map((it, i) => ({ descripcion: it.descripcion.trim(), orden: i + 1 })),
    };
    setGuardando(true);
    try {
      if (form.idOpcionRespuesta) {
        await api.put(`/api/opciones-respuesta/${form.idOpcionRespuesta}`, cuerpo);
        setExito("Opción de respuesta actualizada correctamente.");
      } else {
        await api.post("/api/opciones-respuesta", cuerpo);
        setCreada(cuerpo.nombre.toUpperCase());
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

  async function eliminar() {
    if (!aBorrar?.idOpcionRespuesta) return;
    setBorrando(true);
    setError(null);
    setExito("");
    try {
      await api.del(`/api/opciones-respuesta/${aBorrar.idOpcionRespuesta}${qs({ idUsuario: leerSesion()?.usuario })}`);
      setExito(`Opción de respuesta "${aBorrar.nombre}" eliminada.`);
      await cargar(filtro);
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
          <h1>Opciones de respuesta</h1>
          <p className="sub">Escalas de ítems reutilizables para las preguntas.</p>
        </div>
        <button onClick={() => { setForm({ ...VACIO, items: VACIO.items.map((i) => ({ ...i })) }); setErrores({}); setError(null); setExito(""); }}>+ Nueva opción de respuesta</button>
      </div>

      {exito && <Alert tipo="ok" mensaje={exito} />}
      <ErrorAlert error={error} />

      {creada && (
          <div className="card">
            <p>La opción <strong>{creada}</strong> se ha creado correctamente. ¿Desea cargar otra?</p>
            <div className="row">
              <button type="button" onClick={() => { setCreada(null); setForm({ ...VACIO, items: VACIO.items.map((i) => ({ ...i })) }); setErrores({}); }}>Sí</button>
              <button type="button" className="secundario" onClick={() => setCreada(null)}>No</button>
            </div>
          </div>
      )}

      {form && (
        <form className="card" onSubmit={guardar} noValidate>
          <h2>{form.idOpcionRespuesta ? `Modificar "${form.nombre}"` : "Nueva opción de respuesta"}</h2>
          <div className="grid cols-2">
            <Campo etiqueta="Nombre" error={errores.nombre}>
              <input type="text" value={form.nombre} className={errores.nombre ? "invalido" : ""} onChange={(e) => setForm({ ...form, nombre: e.target.value.toUpperCase() })} />
            </Campo>
            <Campo etiqueta="Descripción">
              <input type="text" value={form.descripcion} onChange={(e) => setForm({ ...form, descripcion: e.target.value.toUpperCase() })} />
            </Campo>
          </div>
          <h2>Ítems (de menor a mayor)</h2>
          {errores.items && <div className="error-campo">{errores.items}</div>}
          {form.items.map((it, i) => (
            <div key={i} className="row" style={{ alignItems: "flex-start" }}>
              <span style={{ paddingTop: ".75rem", width: "1.5rem" }}>{i + 1}.</span>
              <div style={{ flex: 1 }}>
                <input type="text" value={it.descripcion} placeholder="Descripción del ítem" aria-label={`Ítem ${i + 1}`} className={errores[`item${i}`] ? "invalido" : ""} onChange={(e) => setForm({ ...form, items: form.items.map((x, j) => (j === i ? { descripcion: e.target.value.toUpperCase() } : x)) })} />
                {errores[`item${i}`] && <div className="error-campo">{errores[`item${i}`]}</div>}
              </div>
              <button type="button" className="secundario chico" disabled={form.items.length <= 2} style={{ marginTop: ".25rem" }} onClick={() => setForm({ ...form, items: form.items.filter((_, j) => j !== i) })}>Quitar</button>
            </div>
          ))}
          <div className="row" style={{ marginTop: ".75rem" }}>
            <button type="button" className="secundario" onClick={() => setForm({ ...form, items: [...form.items, { descripcion: "" }] })}>+ Agregar ítem</button>
          </div>
          <div className="row" style={{ marginTop: "1rem" }}>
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
          <p className="vacio">No hay opciones de respuesta para mostrar.</p>
        ) : (
          <div className="tabla-scroll">
            <table>
              <thead><tr><th>Nombre</th><th>Ítems</th><th /></tr></thead>
              <tbody>
                {lista.map((o) => (
                  <tr key={o.idOpcionRespuesta}>
                    <td><strong>{o.nombre}</strong><div className="sub" style={{ margin: 0 }}>{o.descripcion}</div></td>
                    <td>{o.opciones.map((i) => `${i.orden}. ${i.descripcion}`).join(" · ")}</td>
                    <td>
                      <div className="row">
                        <button className="secundario chico" onClick={() => { setForm({ idOpcionRespuesta: o.idOpcionRespuesta, nombre: o.nombre, descripcion: o.descripcion ?? "", items: o.opciones.map((i) => ({ descripcion: i.descripcion })) }); setErrores({}); setError(null); setExito(""); window.scrollTo({ top: 0, behavior: "smooth" }); }}>Editar</button>
                        <button className="peligro chico" onClick={() => setABorrar(o)}>Eliminar</button>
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
        <ConfirmDialog titulo="Eliminar opción de respuesta" mensaje={`¿Confirmás la eliminación de "${aBorrar.nombre}"?`} confirmar="Eliminar" procesando={borrando} onConfirmar={eliminar} onCancelar={() => setABorrar(null)} />
      )}
    </>
  );
}
