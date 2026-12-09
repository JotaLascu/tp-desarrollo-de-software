import Link from "next/link";

const MODULOS = [
  { href: "/puestos", categoria: "Modelo de Perfiles", titulo: "Puestos y funciones", desc: "Definir perfiles vacantes, empresas solicitantes y puntajes mínimos por competencia." },
  { href: "/competencias", categoria: "Modelo de Perfiles", titulo: "Competencias", desc: "Administrar competencias técnicas y actitudinales evaluables." },
  { href: "/factores", categoria: "Modelo de Perfiles", titulo: "Factores", desc: "Configurar los factores que componen cada competencia y su orden." },
  { href: "/preguntas", categoria: "Banco de Evaluación", titulo: "Banco de preguntas", desc: "Crear, editar y gestionar preguntas ponderadas por factor." },
  { href: "/opciones-respuesta", categoria: "Banco de Evaluación", titulo: "Opciones de respuesta", desc: "Configurar escalas de respuesta reutilizables para los cuestionarios." },
  { href: "/candidatos", categoria: "Selección", titulo: "Padrón de candidatos", desc: "Importar y actualizar postulantes desde el sistema de gestión de CV." },
  { href: "/evaluar", categoria: "Selección", titulo: "Asignar evaluaciones", desc: "Seleccionar postulantes para un puesto y generar sus claves de acceso." },
  { href: "/orden-merito", categoria: "Resultados", titulo: "Orden de mérito", desc: "Consultar el ranking de candidatos aprobados y el detalle por competencia." },
];

export default function Inicio() {
  return (
    <>
      <h1>Panel de Gestión</h1>
      <p className="sub">Seleccioná un módulo para administrar perfiles, evaluaciones o resultados.</p>
      <div className="grid cols-3">
        {MODULOS.map((m) => (
          <Link key={m.href} href={m.href} className="card menu-card">
            <div className="categoria">{m.categoria}</div>
            <h2>{m.titulo}</h2>
            <div className="sub" style={{ margin: 0 }}>{m.desc}</div>
          </Link>
        ))}
      </div>
    </>
  );
}
