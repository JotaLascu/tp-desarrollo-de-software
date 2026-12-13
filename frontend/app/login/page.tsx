"use client";

import { useState } from "react";
import { useRouter } from "next/navigation";
import { api } from "@/lib/api";
import { guardarSesion } from "@/lib/session";
import type { Sesion } from "@/lib/types";
import { Campo } from "@/components/Campo";
import { ErrorAlert } from "@/components/Alert";

type Modo = "CONSULTOR" | "CANDIDATO";

export default function Login() {
  const router = useRouter();
  const [modo, setModo] = useState<Modo>("CONSULTOR");
  const [usuario, setUsuario] = useState("");
  const [clave, setClave] = useState("");
  const [tipoDoc, setTipoDoc] = useState("DNI");
  const [nroDoc, setNroDoc] = useState("");
  const [errores, setErrores] = useState<Record<string, string>>({});
  const [error, setError] = useState<unknown>(null);
  const [enviando, setEnviando] = useState(false);

  function cambiarModo(nuevo: Modo) {
    setModo(nuevo);
    setUsuario("");
    setClave("");
    setTipoDoc("DNI");
    setNroDoc("");
    setErrores({});
    setError(null);
  }

  function validar(): boolean {
    const e: Record<string, string> = {};
    if (modo === "CONSULTOR") {
      if (!usuario.trim()) e.usuario = "Ingresá tu identificador de usuario.";
      else if (usuario.trim().length > 15) e.usuario = "Máximo 15 caracteres.";
      if (!clave) e.clave = "Ingresá tu contraseña.";
      else if (clave.length > 20) e.clave = "Máximo 20 caracteres.";
    } else {
      if (!nroDoc.trim()) e.nroDoc = "Ingresá tu número de documento.";
      if (!clave.trim()) e.clave = "Ingresá la clave de acceso.";
    }
    setErrores(e);
    return Object.keys(e).length === 0;
  }

  async function enviar(ev: React.FormEvent) {
    ev.preventDefault();
    setError(null);
    if (!validar()) return;
    setEnviando(true);
    try {
      if (modo === "CONSULTOR") {
        const s = await api.post<Sesion>("/api/auth/consultor", { usuario: usuario.trim(), clave });
        guardarSesion(s);
        router.replace("/inicio");
      } else {
        const s = await api.post<Sesion>("/api/auth/candidato", {
          tipoDocumento: tipoDoc,
          nroDocumento: nroDoc.trim(),
          clave: clave.trim(),
        });
        guardarSesion({ ...s, clave: clave.trim() });
        router.replace("/cuestionario");
      }
    } catch (e) {
      setError(e);
      setUsuario("");
      setClave("");
      setNroDoc("");
    } finally {
      setEnviando(false);
    }
  }

  return (
    <div className="narrow">
      <div className="card" style={{ padding: 0, overflow: "hidden" }}>
        <div style={{ background: "var(--navy)", color: "#ffffff", padding: "1.4rem 1.5rem" }}>
          <div style={{ fontSize: ".75rem", color: "#93c5fd", fontWeight: 700, textTransform: "uppercase", letterSpacing: ".06em" }}>
            Portal Corporativo
          </div>
          <h1 style={{ color: "#ffffff", margin: ".15rem 0 0" }}>Capit@l Humano</h1>
          <p style={{ margin: ".25rem 0 0", color: "#cbd5e1", fontSize: ".88rem" }}>
            Plataforma de evaluación de perfiles y competencias
          </p>
        </div>

        <div style={{ padding: "1.5rem" }}>
          <div className="grid cols-2" style={{ gap: ".5rem", marginBottom: "1.25rem" }} role="tablist">
            <button
              type="button"
              role="tab"
              aria-selected={modo === "CONSULTOR"}
              className={modo === "CONSULTOR" ? "" : "secundario"}
              style={{ justifyContent: "center" }}
              onClick={() => cambiarModo("CONSULTOR")}
            >
              Acceso Consultor
            </button>
            <button
              type="button"
              role="tab"
              aria-selected={modo === "CANDIDATO"}
              className={modo === "CANDIDATO" ? "" : "secundario"}
              style={{ justifyContent: "center" }}
              onClick={() => cambiarModo("CANDIDATO")}
            >
              Realizar Cuestionario
            </button>
          </div>

          <ErrorAlert error={error} />

          <form onSubmit={enviar} noValidate>
            {modo === "CONSULTOR" ? (
              <>
                <Campo etiqueta="Usuario corporativo" error={errores.usuario}>
                  <input
                    type="text"
                    value={usuario}
                    maxLength={15}
                    onChange={(e) => setUsuario(e.target.value.toUpperCase())}
                    className={errores.usuario ? "invalido" : ""}
                    autoComplete="username"
                    autoFocus
                  />
                </Campo>
                <Campo etiqueta="Contraseña" error={errores.clave}>
                  <input
                    type="password"
                    value={clave}
                    maxLength={20}
                    onChange={(e) => setClave(e.target.value)}
                    className={errores.clave ? "invalido" : ""}
                    autoComplete="current-password"
                  />
                </Campo>
              </>
            ) : (
              <>
                <Campo etiqueta="Tipo de documento">
                  <select value={tipoDoc} onChange={(e) => setTipoDoc(e.target.value)}>
                    <option value="DNI">DNI</option>
                    <option value="LE">LE</option>
                    <option value="LC">LC</option>
                    <option value="PP">Pasaporte</option>
                  </select>
                </Campo>
                <Campo etiqueta="Número de documento" error={errores.nroDoc}>
                  <input
                    type="text"
                    value={nroDoc}
                    onChange={(e) => setNroDoc(e.target.value)}
                    className={errores.nroDoc ? "invalido" : ""}
                    autoFocus
                  />
                </Campo>
                <Campo etiqueta="Clave de acceso" ayuda="8 caracteres" error={errores.clave}>
                  <input
                    type="password"
                    value={clave}
                    onChange={(e) => setClave(e.target.value.toUpperCase())}
                    className={errores.clave ? "invalido" : ""}
                    maxLength={8}
                    autoComplete="off"
                  />
                </Campo>
              </>
            )}
            <button type="submit" disabled={enviando} style={{ width: "100%", justifyContent: "center", marginTop: ".4rem" }}>
              {enviando ? "Validando..." : "Ingresar"}
            </button>
          </form>
        </div>
      </div>
    </div>
  );
}
