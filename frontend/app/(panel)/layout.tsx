"use client";

import Link from "next/link";
import { usePathname, useRouter } from "next/navigation";
import { cerrarSesion } from "@/lib/session";
import { useSesion } from "@/components/useSesion";
import { Cargando } from "@/components/Cargando";

const SECCIONES = [
  {
    titulo: "General",
    enlaces: [{ href: "/inicio", texto: "Panel principal" }],
  },
  {
    titulo: "Modelo de Perfiles",
    enlaces: [
      { href: "/puestos", texto: "Puestos y funciones" },
      { href: "/competencias", texto: "Competencias" },
      { href: "/factores", texto: "Factores" },
    ],
  },
  {
    titulo: "Banco de Evaluación",
    enlaces: [
      { href: "/preguntas", texto: "Preguntas" },
      { href: "/opciones-respuesta", texto: "Opciones de respuesta" },
    ],
  },
  {
    titulo: "Selección y Resultados",
    enlaces: [
      { href: "/candidatos", texto: "Candidatos" },
      { href: "/evaluar", texto: "Asignar evaluaciones" },
      { href: "/orden-merito", texto: "Orden de mérito" },
    ],
  },
];

export default function PanelLayout({ children }: { children: React.ReactNode }) {
  const sesion = useSesion("CONSULTOR");
  const pathname = usePathname();
  const router = useRouter();

  if (!sesion) return <Cargando texto="Verificando credenciales..." />;

  const salir = () => {
    cerrarSesion();
    router.replace("/login");
  };

  return (
    <div className="app-shell">
      <aside className="sidebar" aria-label="Navegación principal">
        <div className="sidebar-brand">
          <span className="logo">Capit@l Humano</span>
          <span className="tagline">Evaluación de Talento TIC</span>
        </div>

        <nav className="sidebar-nav">
          {SECCIONES.map((sec) => (
            <div key={sec.titulo}>
              <div className="sidebar-grupo">{sec.titulo}</div>
              {sec.enlaces.map((e) => {
                const activo = pathname === e.href || (e.href !== "/inicio" && pathname.startsWith(e.href));
                return (
                  <Link key={e.href} href={e.href} className={activo ? "activo" : ""}>
                    {e.texto}
                  </Link>
                );
              })}
            </div>
          ))}
        </nav>

        <div className="sidebar-footer">
          <div className="usuario-info">
            <strong>{sesion.usuario}</strong>
            <span>Consultor RR.HH.</span>
          </div>
          <button
            className="secundario chico"
            style={{ background: "transparent", color: "#ffffff", borderColor: "rgba(255,255,255,0.3)" }}
            onClick={salir}
          >
            Salir
          </button>
        </div>
      </aside>

      <div className="main-area">
        <header className="topbar">
          <span>Consultora Capit@l Humano · Gestión de Evaluaciones</span>
          <span>Sesión activa: <strong>{sesion.usuario}</strong></span>
        </header>
        <main className="container">{children}</main>
      </div>
    </div>
  );
}
