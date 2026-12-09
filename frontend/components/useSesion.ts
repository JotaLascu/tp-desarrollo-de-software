"use client";

import { useEffect, useState } from "react";
import { useRouter } from "next/navigation";
import { leerSesion } from "@/lib/session";
import type { Rol, Sesion } from "@/lib/types";

/** Devuelve la sesión del rol esperado; si no existe redirige al login. */
export function useSesion(rol: Rol): Sesion | null {
  const router = useRouter();
  const [sesion, setSesion] = useState<Sesion | null>(null);

  useEffect(() => {
    const s = leerSesion();
    if (!s || s.rol !== rol) {
      router.replace("/login");
      return;
    }
    setSesion(s);
  }, [router, rol]);

  return sesion;
}
