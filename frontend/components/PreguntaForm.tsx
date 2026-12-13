"use client";

import { useEffect, useMemo, useState } from "react";
import { useRouter } from "next/navigation";
import { api } from "@/lib/api";
import type { Competencia, Factor, OpcionRespuesta, Pregunta } from "@/lib/types";
import { Alert, ErrorAlert } from "./Alert";
import { Campo } from "./Campo";
import { Cargando } from "./Cargando";

const SUMA_REQUERIDA = 10;

export function PreguntaForm({ idPregunta }: { idPregunta?: number }) {
  const router = useRouter();
  const editando = idPregunta !== undefined;

  const [competencias, setCompetencias] = useState<Competencia[]>([]);
  const [factores, setFactores] = useState<Factor[]>([]);
  const [opciones, setOpciones] = useState<OpcionRespuesta[]>([]);
  const [cargando, setCargando] = useState(true);

  const [codComp, setCodComp] = useState("");
  const [codFactor, setCodFactor] = useState("");
  const [idOpcion, setIdOpcion] = useState("");
  const [nombre, setNombre] = useState("");
  const [enunciado, setEnunciado] = useState("");
  const [descripcion, setDescripcion] = useState("");
  const [pond, setPond] = useState<Record<number, string>>({});

  const [errores, setErrores] = useState<Record<string, string>>({});
  const [error, setError] = useState<unknown>(null);
  const [aviso, setAviso] = useState("");
  const [guardando, setGuardando] = useState(false);
  const [generando, setGenerando] = useState(false);

  const [creada, setCreada] = useState<string | null>(null);

  function limpiar() {
    setCodComp(""); setCodFactor(""); setIdOpcion(""); setNombre(""); setEnunciado("");
    setDescripcion(""); setPond({}); setErrores({}); setError(null); setAviso(""); setCreada(null);
  }

  useEffect(() => {
    async function cargar() {
      try {
        const [comps, facs, ops] = await Promise.all([
          api.get<Competencia[]>("/api/competencias"),
          api.get<Factor[]>("/api/factores"),
          api.get<OpcionRespuesta[]>("/api/opciones-respuesta"),
        ]);
        setCompetencias(comps);
        setFactores(facs);
        setOpciones(ops);
        if (editando) {
          const todas = await api.get<Pregunta[]>("/api/preguntas");
          const p = todas.find((x) => x.idPregunta === idPregunta);
          if (!p) throw new Error("La pregunta no existe.");
          const f = facs.find((x) => x.codigo === p.codigoFactor);
          setCodComp(f?.codigoCompetencia ?? "");
          setCodFactor(p.codigoFactor);
          setIdOpcion(String(p.idOpcionRespuesta ?? ""));
          setNombre(p.nombre);
          setEnunciado(p.enunciado);
          setDescripcion(p.descripcion ?? "");
          setPond(Object.fromEntries(p.ponderaciones.map((x) => [x.idOpcion, String(x.ponderacion ?? "")])));
        }
      } catch (e) {
        setError(e);
      } finally {
        setCargando(false);
      }
    }
    cargar();
  }, [editando, idPregunta]);

  const factoresDeComp = useMemo(() => factores.filter((f) => f.codigoCompetencia === codComp), [factores, codComp]);
  const opcion = useMemo(() => opciones.find((o) => String(o.idOpcionRespuesta) === idOpcion), [opciones, idOpcion]);
  const suma = useMemo(
    () => (opcion?.opciones ?? []).reduce((acc, it) => acc + (Number(pond[it.idOpcion ?? -1]) || 0), 0),
    [opcion, pond],
  );
  const sumaOk = Math.abs(suma - SUMA_REQUERIDA) < 0.001;

  function validar(): boolean {
    const e: Record<string, string> = {};
    if (!editando) {
      if (!codComp) e.competencia = "Seleccioná la competencia.";
      if (!codFactor) e.factor = "Seleccioná el factor.";
      if (!idOpcion) e.opcion = "Seleccioná la opción de respuesta.";
    }
    if (!nombre.trim()) e.nombre = "Ingresá el nombre.";
    else if (nombre.trim().length > 150) e.nombre = "Máximo 150 caracteres.";
    if (!enunciado.trim()) e.enunciado = "Ingresá la pregunta.";
    else if (enunciado.trim().length > 500) e.enunciado = "Máximo 500 caracteres.";
    if (descripcion.length > 500) e.descripcion = "Máximo 500 caracteres.";
    (opcion?.opciones ?? []).forEach((it) => {
      const v = pond[it.idOpcion ?? -1];
      if (v === undefined || v.trim() === "" || Number.isNaN(Number(v)) || Number(v) < 0) e[`pond${it.idOpcion}`] = "Número ≥ 0.";
    });
    if (opcion && !sumaOk) e.suma = `Las ponderaciones deben sumar exactamente ${SUMA_REQUERIDA} (suma actual: ${suma}).`;
    setErrores(e);
    return Object.keys(e).length === 0;
  }

  async function guardar(ev: React.FormEvent) {
    ev.preventDefault();
    setError(null);
    if (!validar()) return;
    const cuerpo: Pregunta = {
      nombre: nombre.trim(),
      enunciado: enunciado.trim(),
      descripcion: descripcion.trim() || null,
      codigoFactor: codFactor,
      idOpcionRespuesta: Number(idOpcion),
      ponderaciones: (opcion?.opciones ?? []).map((it) => ({ idOpcion: it.idOpcion as number, ponderacion: Number(pond[it.idOpcion ?? -1]) })),
    };
    setGuardando(true);
    try {
      if (editando) {
        await api.put(`/api/preguntas/${idPregunta}`, cuerpo);
        router.push(`/preguntas?ok=${encodeURIComponent("La operación ha culminado con éxito")}`);
      } else {
        await api.post("/api/preguntas", cuerpo);
        setCreada(cuerpo.nombre.toUpperCase());
      }
    } catch (e) {
      setError(e);
      window.scrollTo({ top: 0, behavior: "smooth" });
    } finally {
      setGuardando(false);
    }
  }

  async function generarConIA() {
    setError(null);
    setAviso("");
    const comp = competencias.find((c) => c.codigo === codComp);
    const fac = factores.find((f) => f.codigo === codFactor);
    if (!comp || !fac) {
      setErrores({ ...errores, competencia: comp ? "" : "Seleccioná la competencia.", factor: fac ? "" : "Seleccioná el factor." });
      return;
    }
    setGenerando(true);
    try {
      const sugerida = await api.post<Pregunta>("/api/preguntas/generar-ia", {
        competencia: comp.nombre,
        factor: fac.nombre,
        descripcion,
        opciones: (opcion?.opciones ?? []).map((i) => i.descripcion),
      });
      setNombre(sugerida.nombre ?? "");
      setEnunciado(sugerida.enunciado ?? "");
      setDescripcion(sugerida.descripcion ?? "");
      setAviso("Pregunta sugerida por IA. Revisala y completá las ponderaciones antes de guardar.");
    } catch (e) {
      setError(e);
    } finally {
      setGenerando(false);
    }
  }

  if (cargando) return <Cargando />;

  if (creada) {
    return (
        <div className="card narrow">
          <h1>Pregunta creada</h1>
          <p>La pregunta <strong>{creada}</strong> se ha creado correctamente. ¿Desea cargar otra?</p>
          <div className="row">
            <button type="button" onClick={limpiar}>Sí</button>
            <button type="button" className="secundario" onClick={() => router.push(`/preguntas?ok=${encodeURIComponent(`La pregunta ${creada} se ha creado correctamente.`)}`)}>No</button>
          </div>
        </div>
    );
  }

  return (
    <>
      <h1>{editando ? "Modificar pregunta" : "Nueva pregunta"}</h1>
      <p className="sub">{editando ? "Podés modificar nombre, enunciado, descripción y ponderaciones." : "Seleccioná competencia, factor y escala de respuesta, y asigná las ponderaciones (suma 10)."}</p>
      <ErrorAlert error={error} />
      {aviso && <Alert tipo="warn" mensaje={aviso} />}

      <form className="card" onSubmit={guardar} noValidate>
        <div className="grid cols-3">
          <Campo etiqueta="Competencia" error={errores.competencia}>
            <select value={codComp} disabled={editando} className={errores.competencia ? "invalido" : ""} onChange={(e) => { setCodComp(e.target.value); setCodFactor(""); }}>
              <option value="">Seleccionar...</option>
              {competencias.map((c) => <option key={c.codigo} value={c.codigo}>{c.nombre}</option>)}
            </select>
          </Campo>
          <Campo etiqueta="Factor" error={errores.factor}>
            <select value={codFactor} disabled={editando || !codComp} className={errores.factor ? "invalido" : ""} onChange={(e) => setCodFactor(e.target.value)}>
              <option value="">Seleccionar...</option>
              {factoresDeComp.map((f) => <option key={f.codigo} value={f.codigo}>{f.nombre}</option>)}
            </select>
          </Campo>
          <Campo etiqueta="Opción de respuesta" error={errores.opcion}>
            <select value={idOpcion} disabled={editando} className={errores.opcion ? "invalido" : ""} onChange={(e) => { setIdOpcion(e.target.value); setPond({}); }}>
              <option value="">Seleccionar...</option>
              {opciones.map((o) => <option key={o.idOpcionRespuesta} value={o.idOpcionRespuesta}>{o.nombre}</option>)}
            </select>
          </Campo>
        </div>

        <Campo etiqueta="Nombre" error={errores.nombre}>
          <input type="text" value={nombre} className={errores.nombre ? "invalido" : ""} onChange={(e) => setNombre(e.target.value.toUpperCase() )} />
        </Campo>
        <Campo etiqueta="Pregunta (enunciado)" error={errores.enunciado}>
          <textarea value={enunciado} className={errores.enunciado ? "invalido" : ""} onChange={(e) => setEnunciado(e.target.value.toUpperCase() )} />
        </Campo>
        <Campo etiqueta="Descripción" ayuda="opcional" error={errores.descripcion}>
          <textarea value={descripcion} onChange={(e) => setDescripcion(e.target.value.toUpperCase() )} />
        </Campo>

        {!editando && (
          <div className="row" style={{ marginBottom: "1rem" }}>
            <button type="button" className="secundario" onClick={generarConIA} disabled={generando}>
              {generando ? "Generando..." : "Generar sugerencia con IA"}
            </button>
          </div>
        )}

        {opcion && (
          <>
            <h2>Ponderación de cada ítem</h2>
            {(opcion.opciones ?? []).map((it) => (
              <div key={it.idOpcion} className="row" style={{ alignItems: "flex-start" }}>
                <div style={{ flex: 1, paddingTop: ".6rem" }}>{it.orden}. {it.descripcion}</div>
                <div style={{ width: 130 }}>
                  <input type="number" min={0} step="0.1" aria-label={`Ponderación de ${it.descripcion}`} value={pond[it.idOpcion ?? -1] ?? ""} className={errores[`pond${it.idOpcion}`] ? "invalido" : ""} onChange={(e) => setPond({ ...pond, [it.idOpcion ?? -1]: e.target.value })} />
                  {errores[`pond${it.idOpcion}`] && <div className="error-campo">{errores[`pond${it.idOpcion}`]}</div>}
                </div>
              </div>
            ))}
            <p style={{ marginTop: ".75rem" }}>
              Suma: <strong>{suma}</strong> / {SUMA_REQUERIDA}{" "}
              <span className={`badge ${sumaOk ? "ok" : "no"}`}>{sumaOk ? "correcta" : "debe ser 10"}</span>
            </p>
            {errores.suma && <div className="error-campo">{errores.suma}</div>}
          </>
        )}

        <div className="row" style={{ marginTop: "1.25rem" }}>
          <button type="submit" disabled={guardando}>{guardando ? "Guardando..." : "Aceptar"}</button>
          <button type="button" className="secundario" onClick={() => router.push("/preguntas")}>Cancelar</button>
        </div>
      </form>
    </>
  );
}
