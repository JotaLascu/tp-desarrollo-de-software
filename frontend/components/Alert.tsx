"use client";

import { ApiError } from "@/lib/api";

interface Props {
  tipo: "error" | "ok" | "warn";
  mensaje: string;
  detalles?: string[];
}

export function Alert({ tipo, mensaje, detalles = [] }: Props) {
  return (
    <div className={`alert ${tipo}`} role={tipo === "error" ? "alert" : "status"}>
      <strong>{mensaje}</strong>
      {detalles.length > 0 && (
        <ul>
          {detalles.map((d, i) => (
            <li key={i}>{d}</li>
          ))}
        </ul>
      )}
    </div>
  );
}

/** Convierte cualquier error capturado en un mensaje + detalles para mostrar al usuario. */
export function ErrorAlert({ error }: { error: unknown }) {
  if (!error) return null;
  if (error instanceof ApiError) {
    return <Alert tipo="error" mensaje={error.message} detalles={error.detalles} />;
  }
  return <Alert tipo="error" mensaje="Ocurrió un error inesperado." />;
}
