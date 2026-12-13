// Tipos del frontend (reflejan los DTO del backend).

export type Rol = "CONSULTOR" | "CANDIDATO";

export interface Sesion {
  token: string;
  rol: Rol;
  usuario: string;
  expiraEn: string;
  /** Solo candidatos: clave de acceso ingresada (se usa para iniciar el cuestionario). */
  clave?: string;
}

export interface CompetenciaRequerida {
  codigoCompetencia: string;
  nombreCompetencia?: string;
  puntajeMinimo: number | null;
}

export interface Puesto {
  codigo: string;
  nombre: string;
  descripcion?: string;
  empresa: string;
  activo?: boolean;
  caracteristicas: CompetenciaRequerida[];
}

export interface Competencia {
  codigo: string;
  nombre: string;
  descripcion?: string;
  activo?: boolean;
  tipoCompetencia: "TECNICA" | "ACTITUDINAL";
  tecnologia?: string | null;
  comportamiento?: string | null;
}

export interface Factor {
  codigo: string;
  nombre: string;
  descripcion?: string;
  numeroOrden: number | null;
  activo?: boolean;
  codigoCompetencia: string;
}

export interface ItemOpcion {
  idOpcion?: number | null;
  descripcion: string;
  orden: number | null;
}

export interface OpcionRespuesta {
  idOpcionRespuesta?: number;
  nombre: string;
  descripcion?: string;
  opciones: ItemOpcion[];
}

export interface Ponderacion {
  idOpcion: number;
  ponderacion: number | null;
}

export interface Pregunta {
  idPregunta?: number;
  nombre: string;
  enunciado: string;
  descripcion?: string | null;
  codigoFactor: string;
  idOpcionRespuesta: number | null;
  activo?: boolean;
  ponderaciones: Ponderacion[];
}

export interface Candidato {
  nroCandidato: string;
  apellido: string;
  nombre: string;
  tipoDocumento: string;
  nroDocumento: string;
}

export interface ResultadoImportacion {
  cantidadCreados: number;
  cantidadActualizados: number;
  cantidadEliminados: number;
  filasRechazadas: string[];
}

export interface CandidatoCuestionario {
  idCuestionario: number;
  nombreCompleto: string;
  tipoDocumento: string;
  nroDocumento: string;
  claveAcceso: string;
  estado: string;
  bloquesTotales: number;
  bloquesCompletados: number;
}

export interface Evaluacion {
  idEvaluacion: number;
  codigoPuesto: string;
  fechaCreacion: string;
  cantidadCuestionarios: number;
}

export interface PreguntaBloque {
  idPreguntaSeleccionada: number;
  orden: number;
  enunciado: string;
  opciones: ItemOpcion[];
  idOpcionElegida?: number | null;
}

export interface ResultadoCuestionario {
  idResultado: number;
  puntajeTotal: number;
  aprobado: boolean;
}

export interface CompetenciaPuntaje {
  codigo: string;
  nombre: string;
  puntaje: number;
  puntajeMinimo: number | null;
}

export interface OrdenMeritoItem {
  posicion: number;
  nroCandidato: number;
  apellido: string;
  nombre: string;
  tipoDocumento: string;
  nroDocumento: string;
  email: string;
  puntajeTotal: number;
  aprobado: boolean;
  estadoCuestionario: string;
  fechaInicio?: string | null;
  fechaFin?: string | null;
  ultimoIngreso?: string | null;
  cantidadAccesos?: number | null;
  detalleCompetencias: CompetenciaPuntaje[];
}

export interface OrdenMerito {
  codigoPuesto: string;
  nombrePuesto: string;
  nombreEmpresa: string;
  totalEvaluados: number;
  totalAprobados: number;
  ranking: OrdenMeritoItem[];
  otros: OrdenMeritoItem[];
}

export interface Documento {
  contenido: string; // base64
  nombreArchivo: string;
  extension: string;
  contentType: string;
}
