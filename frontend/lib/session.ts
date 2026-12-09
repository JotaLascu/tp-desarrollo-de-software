import type { Rol, Sesion } from "./types";

const CLAVE = "capitalhumano.sesion";

export function guardarSesion(s: Sesion): void {
  localStorage.setItem(CLAVE, JSON.stringify(s));
}

export function leerSesion(): Sesion | null {
  try {
    const raw = localStorage.getItem(CLAVE);
    if (!raw) return null;
    const s = JSON.parse(raw) as Sesion;
    if (new Date(s.expiraEn).getTime() < Date.now()) {
      localStorage.removeItem(CLAVE);
      return null;
    }
    return s;
  } catch {
    return null;
  }
}

export function cerrarSesion(): void {
  localStorage.removeItem(CLAVE);
}

export function esRol(s: Sesion | null, rol: Rol): s is Sesion {
  return s !== null && s.rol === rol;
}
