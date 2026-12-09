"use client";

import Link from "next/link";
import { useCallback, useEffect, useState } from "react";
import { api, qs } from "@/lib/api";
import { leerSesion } from "@/lib/session";
import type { Puesto } from "@/lib/types";
import { Alert, ErrorAlert } from "@/components/Alert";
import { Cargando } from "@/components/Cargando";
import { ConfirmDialog } from "@/components/ConfirmDialog";

export default function Puestos() {
  const [lista, setLista] = useState<Puesto[] | null>(null);
  const [f, setF] = useState({ codigo: "", nombre: "", empresa: "" });
  const [error, setError] = useState<unknown>(null);
  const [exito, setExito] = useState("");
  const [aBorrar, setABorrar] = useState<Puesto | null>(null);
  const [borrando, setBorrando] = useState(false);

  const cargar = useCallback(async (filtro: typeof f) => {
    setLista(null);
    try {
      setLista(await api.get<Puesto[]>(`/api/puestos${qs(filtro)}`));
    } catch (e) {
      setError(e);
      setLista([]);
    }
  }, []);

  useEffect(() => {
    const ok = new URLSearchParams(window.location.search).get("ok");
    if (ok) setExito(ok);
    cargar({ codigo: "", nombre: "", empresa: "" });
  }, [cargar]);

  async function darDeBaja() {
    if (!aBorrar) return;
    setBorrando(true);
    setError(null);
    setExito("");
    try {
      await api.del(`/api/puestos/${encodeURIComponent(aBorrar.codigo)}${qs({ idUsuario: leerSesion()?.usuario })}`);
      setExito(`Puesto ${aBorrar.codigo} dado de baja.`);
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
          <h1>Puestos</h1>
          <p className="sub">Puestos de trabajo y competencias requeridas.</p>
        </div>
        <Link href="/puestos/nuevo" className="btn">+ Nuevo puesto</Link>
      </div>

      {exito && <Alert tipo="ok" mensaje={exito} />}
      <ErrorAlert error={error} />

      <div className="card">
        <form className="row" onSubmit={(e) => { e.preventDefault(); setError(null); cargar(f); }}>
          <input type="text" placeholder="Código" value={f.codigo} onChange={(e) => setF({ ...f, codigo: e.target.value })} style={{ maxWidth: 160 }} aria-label="Código" />
          <input type="text" placeholder="Nombre" value={f.nombre} onChange={(e) => setF({ ...f, nombre: e.target.value })} style={{ maxWidth: 220 }} aria-label="Nombre" />
          <input type="text" placeholder="Empresa" value={f.empresa} onChange={(e) => setF({ ...f, empresa: e.target.value })} style={{ maxWidth: 220 }} aria-label="Empresa" />
          <button type="submit" className="secundario">Buscar</button>
        </form>
        {lista === null ? <Cargando /> : lista.length === 0 ? (
          <p className="vacio">No hay puestos para mostrar.</p>
        ) : (
          <div className="tabla-scroll">
            <table>
              <thead><tr><th>Código</th><th>Nombre</th><th>Empresa</th><th>Competencias requeridas</th><th /></tr></thead>
              <tbody>
                {lista.map((p) => (
                  <tr key={p.codigo}>
                    <td className="clave">{p.codigo}</td>
                    <td>{p.nombre}</td>
                    <td>{p.empresa}</td>
                    <td>{p.caracteristicas.map((c) => `${c.nombreCompetencia ?? c.codigoCompetencia} (≥ ${c.puntajeMinimo})`).join(" · ")}</td>
                    <td>
                      <div className="row">
                        <Link className="btn secundario chico" href={`/puestos/${encodeURIComponent(p.codigo)}`} >Editar</Link>
                        <button className="peligro chico" onClick={() => setABorrar(p)}>Baja</button>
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
        <ConfirmDialog titulo="Dar de baja puesto" mensaje={`¿Confirmás la baja del puesto "${aBorrar.nombre}"?`} confirmar="Dar de baja" procesando={borrando} onConfirmar={darDeBaja} onCancelar={() => setABorrar(null)} />
      )}
    </>
  );
}
