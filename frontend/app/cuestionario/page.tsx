"use client";

import { useCallback, useEffect, useState } from "react";
import { useRouter } from "next/navigation";
import { api } from "@/lib/api";
import { cerrarSesion } from "@/lib/session";
import { useSesion } from "@/components/useSesion";
import type { CandidatoCuestionario, PreguntaBloque, ResultadoCuestionario } from "@/lib/types";
import { Alert, ErrorAlert } from "@/components/Alert";
import { Cargando } from "@/components/Cargando";

type Etapa = "inicio" | "bloque" | "fin";

export default function Cuestionario() {
  const sesion = useSesion("CANDIDATO");
  const router = useRouter();
  const [etapa, setEtapa] = useState<Etapa>("inicio");
  const [info, setInfo] = useState<CandidatoCuestionario | null>(null);
  const [preguntas, setPreguntas] = useState<PreguntaBloque[]>([]);
  const [elegidas, setElegidas] = useState<Record<number, number>>({});
  const [bloqueNro, setBloqueNro] = useState(1);
  const [resultado, setResultado] = useState<ResultadoCuestionario | null>(null);
  const [error, setError] = useState<unknown>(null);
  const [faltantes, setFaltantes] = useState(false);
  const [trabajando, setTrabajando] = useState(false);

  const salir = useCallback(() => {
    cerrarSesion();
    router.replace("/login");
  }, [router]);

  const cargarBloque = useCallback(async (id: number) => {
    const bloque = await api.get<PreguntaBloque[]>(`/api/cuestionarios/${id}/bloque-actual`);
    return bloque;
  }, []);

  async function comenzar() {
    if (!sesion?.clave) return;
    setError(null);
    setTrabajando(true);
    try {
      const c = await api.post<CandidatoCuestionario>("/api/cuestionarios/iniciar", { claveAcceso: sesion.clave });
      setInfo(c);
      setBloqueNro(c.bloquesCompletados + 1);
      const b = await cargarBloque(c.idCuestionario);
      if (b.length === 0) {
        await finalizar(c.idCuestionario);
      } else {
        prepararBloque(b);
        setEtapa("bloque");
      }
    } catch (e) {
      setError(e);
    } finally {
      setTrabajando(false);
    }
  }

  function prepararBloque(b: PreguntaBloque[]) {
    setPreguntas(b);
    setElegidas(Object.fromEntries(b.filter((p) => p.idOpcionElegida).map((p) => [p.idPreguntaSeleccionada, p.idOpcionElegida as number])));
    setFaltantes(false);
  }

  async function finalizar(id: number) {
    setResultado(await api.post<ResultadoCuestionario>(`/api/cuestionarios/${id}/finalizar`));
    setEtapa("fin");
  }

  async function continuar() {
    if (!info) return;
    setError(null);
    if (preguntas.some((p) => !elegidas[p.idPreguntaSeleccionada])) {
      setFaltantes(true);
      return;
    }
    setFaltantes(false);
    setTrabajando(true);
    try {
      for (const p of preguntas) {
        await api.post("/api/cuestionarios/respuestas", { idPreguntaSeleccionada: p.idPreguntaSeleccionada, idOpcion: elegidas[p.idPreguntaSeleccionada] });
      }
      const quedan = await api.post<boolean>(`/api/cuestionarios/${info.idCuestionario}/avanzar`);
      if (quedan) {
        const b = await cargarBloque(info.idCuestionario);
        prepararBloque(b);
        setBloqueNro((n) => n + 1);
        window.scrollTo({ top: 0, behavior: "smooth" });
      } else {
        await finalizar(info.idCuestionario);
      }
    } catch (e) {
      setError(e);
    } finally {
      setTrabajando(false);
    }
  }

  useEffect(() => {
    if (etapa === "fin") return;
    const antes = (e: BeforeUnloadEvent) => { if (etapa === "bloque") e.preventDefault(); };
    window.addEventListener("beforeunload", antes);
    return () => window.removeEventListener("beforeunload", antes);
  }, [etapa]);

  if (!sesion) return <Cargando texto="Verificando sesión..." />;

  const total = info?.bloquesTotales ?? 1;

  return (
    <div className="container" style={{ maxWidth: 760 }}>
      <div className="row between">
        <h1>Evaluación de Perfil · Cuestionario</h1>
        <button className="secundario chico" onClick={salir}>Salir</button>
      </div>
      <ErrorAlert error={error} />

      {etapa === "inicio" && (
        <div className="card">
          <h2>Bienvenido/a</h2>
          <p>Vas a responder un cuestionario dividido en bloques. Tené en cuenta:</p>
          <ul>
            <li>Tenés un tiempo máximo para completarlo, que corre desde que comenzás.</li>
            <li>Podés ingresar hasta 3 veces con tu clave.</li>
            <li>Debés responder todas las preguntas de un bloque para pasar al siguiente.</li>
          </ul>
          <button onClick={comenzar} disabled={trabajando}>{trabajando ? "Iniciando..." : "Comenzar cuestionario"}</button>
        </div>
      )}

      {etapa === "bloque" && info && (
        <div className="card">
          <div className="row between">
            <strong>Bloque {Math.min(bloqueNro, total)} de {total}</strong>
            <span className="sub" style={{ margin: 0 }}>{info.nombreCompleto}</span>
          </div>
          <div className="progreso" role="progressbar" aria-valuenow={bloqueNro - 1} aria-valuemin={0} aria-valuemax={total}>
            <div style={{ width: `${((bloqueNro - 1) / total) * 100}%` }} />
          </div>
          {faltantes && <Alert tipo="error" mensaje="Respondé todas las preguntas del bloque para continuar." />}
          {preguntas.map((p, i) => (
            <fieldset key={p.idPreguntaSeleccionada} style={{ border: 0, padding: 0, margin: "0 0 1.25rem" }}>
              <legend style={{ fontWeight: 600 }}>{i + 1}. {p.enunciado}</legend>
              {p.opciones.map((o) => (
                <label key={o.idOpcion} className={`opcion ${elegidas[p.idPreguntaSeleccionada] === o.idOpcion ? "elegida" : ""}`}>
                  <input type="radio" name={`p${p.idPreguntaSeleccionada}`} checked={elegidas[p.idPreguntaSeleccionada] === o.idOpcion} onChange={() => setElegidas({ ...elegidas, [p.idPreguntaSeleccionada]: o.idOpcion as number })} />
                  {o.descripcion}
                </label>
              ))}
              {faltantes && !elegidas[p.idPreguntaSeleccionada] && <div className="error-campo">Falta responder esta pregunta.</div>}
            </fieldset>
          ))}
          <button onClick={continuar} disabled={trabajando}>
            {trabajando ? "Guardando..." : bloqueNro >= total ? "Finalizar cuestionario" : "Guardar y continuar"}
          </button>
        </div>
      )}

      {etapa === "fin" && resultado && (
        <div className="card">
          <Alert tipo="ok" mensaje="¡Cuestionario completado! Muchas gracias por tu participación." />
          <p>Tus respuestas fueron registradas. El equipo de selección se pondrá en contacto contigo.</p>
          <button onClick={salir}>Finalizar</button>
        </div>
      )}
    </div>
  );
}
