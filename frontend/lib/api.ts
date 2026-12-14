import type { Documento } from "./types";

export const API_URL = process.env.NEXT_PUBLIC_API_URL ?? "http://localhost:8080";

/** Error de la API: refleja el payload ResultadoValidacionDTO del backend. */
export class ApiError extends Error {
  status: number;
  codigo: string;
  detalles: string[];

  constructor(status: number, codigo: string, mensaje: string, detalles: string[] = []) {
    super(mensaje);
    this.status = status;
    this.codigo = codigo;
    this.detalles = detalles;
  }
}

async function request<T>(path: string, init?: RequestInit): Promise<T> {
  let resp: Response;
  try {
    resp = await fetch(`${API_URL}${path}`, init);
  } catch {
    throw new ApiError(0, "SIN_CONEXION", "No se pudo conectar con el servidor. Verifique que el backend esté en ejecución.");
  }
  if (resp.status === 204) {
    return undefined as T;
  }
  const texto = await resp.text();
  let datos: unknown = null;
  if (texto) {
    try {
      datos = JSON.parse(texto);
    } catch {
      datos = null;
    }
  }
  if (!resp.ok) {
    const e = (datos ?? {}) as { codigo?: string; mensaje?: string; detalles?: string[] };
    throw new ApiError(
      resp.status,
      e.codigo ?? "ERROR",
      e.mensaje ?? `Error inesperado del servidor (${resp.status}).`,
      e.detalles ?? [],
    );
  }
  return datos as T;
}

const json = (method: string, body?: unknown): RequestInit => ({
  method,
  headers: { "Content-Type": "application/json" },
  body: body === undefined ? undefined : JSON.stringify(body),
});

export function qs(params: Record<string, string | number | undefined | null>): string {
  const p = new URLSearchParams();
  Object.entries(params).forEach(([k, v]) => {
    if (v !== undefined && v !== null && String(v).trim() !== "") p.set(k, String(v).trim());
  });
  const s = p.toString();
  return s ? `?${s}` : "";
}

export const api = {
  get: <T>(path: string) => request<T>(path),
  post: <T>(path: string, body?: unknown) => request<T>(path, json("POST", body)),
  put: <T>(path: string, body?: unknown) => request<T>(path, json("PUT", body)),
  del: <T = void>(path: string) => request<T>(path, { method: "DELETE" }),
  upload: <T>(path: string, campo: string, archivo: File) => {
    const fd = new FormData();
    fd.append(campo, archivo);
    return request<T>(path, { method: "POST", body: fd });
  },
};

export interface ResultadoDescarga {
  metodo: "picker" | "descarga";
  nombreArchivo: string;
  detalleUbicacion: string;
}

/** Descarga en el navegador un documento recibido del backend (contenido en base64). */
export async function descargarDocumento(doc: Documento): Promise<ResultadoDescarga | null> {
  const bytes = Uint8Array.from(atob(doc.contenido), (c) => c.charCodeAt(0));
  const blob = new Blob([bytes], { type: doc.contentType });

  const pickerWindow = window as Window & {
    showSaveFilePicker?: (options?: {
      suggestedName?: string;
      types?: Array<{
        description?: string;
        accept: Record<string, string[]>;
      }>;
    }) => Promise<FileSystemFileHandle>;
  };

  if (typeof pickerWindow.showSaveFilePicker === "function") {
    try {
      const handle = await pickerWindow.showSaveFilePicker({
        suggestedName: doc.nombreArchivo,
        types: [
          {
            description: "Planilla CSV compatible con Excel",
            accept: { "text/csv": [".csv"] },
          },
        ],
      });
      const writable = await handle.createWritable();
      await writable.write(blob);
      await writable.close();

      return {
        metodo: "picker",
        nombreArchivo: handle.name || doc.nombreArchivo,
        detalleUbicacion: "en la ubicación elegida en el cuadro de guardado",
      };
    } catch (err) {
      if (err instanceof DOMException && err.name === "AbortError") {
        return null;
      }
    }
  }

  const url = URL.createObjectURL(blob);
  const a = document.createElement("a");
  a.href = url;
  a.download = doc.nombreArchivo;
  document.body.appendChild(a);
  a.click();
  a.remove();
  URL.revokeObjectURL(url);

  return {
    metodo: "descarga",
    nombreArchivo: doc.nombreArchivo,
    detalleUbicacion: "en la carpeta de descargas configurada en tu navegador",
  };
}
