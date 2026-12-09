"use client";

import { useEffect } from "react";
import { useRouter } from "next/navigation";
import { leerSesion } from "@/lib/session";

/** Redirige según la sesión: consultor -> panel, candidato -> cuestionario, sin sesión -> login. */
export default function Raiz() {
  const router = useRouter();
  useEffect(() => {
    const s = leerSesion();
    router.replace(!s ? "/login" : s.rol === "CONSULTOR" ? "/inicio" : "/cuestionario");
  }, [router]);
  return <p style={{ padding: "2rem" }}><span className="spinner" /> Cargando...</p>;
}
