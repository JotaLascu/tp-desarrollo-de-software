"use client";

import type { ReactNode } from "react";

interface Props {
  etiqueta: string;
  error?: string;
  ayuda?: string;
  children: ReactNode;
}

/** Etiqueta + control + mensaje de error de validación. */
export function Campo({ etiqueta, error, ayuda, children }: Props) {
  return (
    <label className="campo">
      {etiqueta} {ayuda && <span className="hint">({ayuda})</span>}
      {children}
      {error && <div className="error-campo" role="alert">{error}</div>}
    </label>
  );
}
