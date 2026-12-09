export function fechaHora(iso: string): string {
  const d = new Date(iso);
  return isNaN(d.getTime()) ? iso : d.toLocaleString("es-AR");
}

export function numero(n: number | null | undefined, decimales = 2): string {
  return n === null || n === undefined ? "-" : n.toLocaleString("es-AR", { maximumFractionDigits: decimales, minimumFractionDigits: 0 });
}
