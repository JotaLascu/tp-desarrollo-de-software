export function Cargando({ texto = "Cargando..." }: { texto?: string }) {
  return (
    <p className="vacio">
      <span className="spinner" /> {texto}
    </p>
  );
}
