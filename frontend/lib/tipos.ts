/**
 * Tipos de los DTO de la API (paquete `utnopina.dto`), con los mismos nombres de campo.
 * Los campos `estado` valen "ACTIVO" o "INACTIVO" (alumnos: también "PENDIENTE_ACTIVACION").
 */

/** Rol de la sesión. */
export type Rol = "ALUMNO" | "ADMINISTRADOR";

/** Sesión abierta (CU02 y CU13). */
export interface SesionDTO {
  token: string;
  nombreUsuario: string;
  rol: Rol;
  opcionesMenu: string[];
  primerIngreso: boolean;
}

/** Cuerpo de las respuestas de error. */
export interface ErrorDTO {
  estado: number;
  mensaje: string;
  errores: Record<string, string> | null;
  fecha: string;
}

/** Página de un listado del administrador (10 elementos). */
export interface PaginaDTO<T> {
  elementos: T[];
  pagina: number;
  tamanio: number;
  totalElementos: number;
  totalPaginas: number;
}

export interface PerfilAlumnoDTO {
  nombre: string;
  apellido: string;
  dni: string;
  legajo: number;
  correoInstitucional: string;
  carreras: string[];
}

export interface CarreraDTO {
  id: number;
  nombre: string;
  estado: string | null;
}

export interface MateriaDTO {
  id: number;
  nombre: string;
  descripcion: string | null;
  carreras: string[] | null;
  estado: string | null;
}

export interface AnioPlanDTO {
  anio: number;
  materias: MateriaDTO[];
}

export interface PlanCarreraDTO {
  carrera: CarreraDTO;
  anios: AnioPlanDTO[];
}

export interface DocenteMateriaDTO {
  dniDocente: string;
  apellidoYNombre: string;
  activo: boolean;
  scoringGeneral: number | null;
  cantidadOpiniones: number;
  opinionesSuficientes: boolean;
}

export interface CaracteristicaDTO {
  nombre: string;
  promedio: number | null;
  /** Posición 0 = 1 araña … posición 4 = 5 arañas. */
  cantidadPorPuntuacion: number[];
}

export interface ResumenSiNoDTO {
  pregunta: string;
  cantidadSi: number;
  cantidadNo: number;
}

export interface ValoracionDTO {
  docente: string;
  materia: string;
  carrera: string;
  scoringGeneral: number | null;
  cantidadOpiniones: number;
  caracteristicas: CaracteristicaDTO[];
  preguntasSiNo: ResumenSiNoDTO[];
}

export interface MateriaEnCursoDTO {
  id: number | null;
  legajo: number | null;
  idCarrera: number | null;
  carrera: string | null;
  idMateria: number | null;
  materia: string | null;
}

export interface DocenteDTO {
  dni: string;
  nombre: string;
  apellido: string;
  estado: string | null;
}

export interface RespuestaDTO {
  idPregunta: number;
  aranias: number | null;
  valorSiNo: boolean | null;
}

export interface OpinionDTO {
  idOpinion: number | null;
  dniDocente: string | null;
  idMateria: number | null;
  idCarrera: number | null;
  respuestas: RespuestaDTO[];
}

export interface OpinionPropiaDTO {
  idOpinion: number;
  docente: string;
  materia: string;
  carrera: string;
  anioPlan: number;
  respuestas: RespuestaDTO[];
  modificable: boolean;
}

export interface AlumnoDTO {
  legajo: number | null;
  dni: string;
  nombre: string;
  apellido: string;
  correoInstitucional: string;
  idsCarreras: number[];
  carreras: string[] | null;
  estado: string | null;
}

export interface AsociacionCarreraMateriaDTO {
  idCarrera: number | null;
  idMateria: number | null;
  anioPlan: number;
  materia: string | null;
  materiaActiva: boolean;
}

export interface AsignacionDTO {
  id: number | null;
  dniDocente: string | null;
  docente: string | null;
  idCarrera: number | null;
  idMateria: number | null;
}

/** Tipos de datos de la importación (CU36). */
export type TipoImportacion =
  | "ALUMNOS"
  | "CARRERAS"
  | "MATERIAS"
  | "DOCENTES"
  | "ASOCIACIONES"
  | "MATERIAS_EN_CURSO"
  | "ASIGNACIONES";

export interface FilaRechazadaDTO {
  numeroFila: number;
  motivo: string;
}

export interface ResultadoImportacionDTO {
  filasRegistradas: number;
  filasRechazadas: FilaRechazadaDTO[];
}
