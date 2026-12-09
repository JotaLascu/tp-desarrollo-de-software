import type { Metadata } from "next";
import "./globals.css";

export const metadata: Metadata = {
  title: "Capit@l Humano | Gestión de Evaluaciones de Perfiles",
  description: "Plataforma corporativa de evaluación de competencias técnicas y actitudinales",
};

export default function RootLayout({ children }: { children: React.ReactNode }) {
  return (
    <html lang="es">
      <body>{children}</body>
    </html>
  );
}
