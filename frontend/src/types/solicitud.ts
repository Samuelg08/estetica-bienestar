import type { ServicioResponse } from './service';

export interface SolicitudServicioRequest {
  proveedorId: string;
  servicioId: string;
  fechaHora: string;
  direccion: string;
  barrio: string;
  informacionComplementaria?: string;
  observaciones?: string;
  clienteId?: string;
}

export interface SolicitudServicioResponse {
  id: string;
  clienteId: string;
  proveedorId: string;
  proveedorNombre?: string | null;
  proveedorTitulo?: string | null;
  proveedorTelefono?: string | null;
  servicioId: string;
  servicioNombre: string;
  servicioPrecio: number;
  servicioDuracionMinutos: number;
  fechaHoraInicio: string;
  fechaHoraFin: string;
  fechaContrapropuestaInicio: string | null;
  fechaContrapropuestaFin: string | null;
  notaContrapropuesta: string | null;
  direccionAtencion: string;
  barrio: string;
  informacionComplementaria: string | null;
  observaciones: string | null;
  estado: string;
  motivoRechazo: string | null;
  motivoCancelacion: string | null;
  canceladoPor?: string | null;
  fechaCancelacion?: string | null;
  fechaCompletada?: string | null;
  zonasAtencionProveedor?: string[];
  notaOrientativaZona?: string | null;
  fechaCreacion: string;
  fechaUltimaActualizacion: string;
  observacionesCierre?: string | null;
}

export type EstadoSolicitud = 'Pendiente' | 'Aceptada' | 'Rechazada' | 'Cancelada' | 'Completada' | 'Sugerida' | 'Contrapropuesta';

export type OrdenSolicitud = 'fechaCreacion' | 'fechaHoraInicio';

export type DireccionOrden = 'asc' | 'desc';

export interface FiltroSolicitudes {
  estado?: EstadoSolicitud;
  pagina?: number;
  tamano?: number;
  orden?: OrdenSolicitud;
  direccion?: DireccionOrden;
}

export interface PaginaResponse<T> {
  contenido: T[];
  pagina: number;
  tamano: number;
  totalElementos: number;
  totalPaginas: number;
}

export interface ProveedorResumen {
  id: string;
  nombreCompleto: string;
  zonaAtencion: string;
  zonasAtencion?: string[];
  descripcionPerfil: string | null;
  servicios: ServicioResponse[];
}

export interface Disponibilidad {
  id: string;
  proveedorId: string;
  diaSemana?: string | null;
  horaInicio?: string | null;
  horaFin?: string | null;
  fechaInicio?: string | null;
  fechaFin?: string | null;
  tipo: 'D' | 'N';
}

export interface SlotHorario {
  horaInicio: string;
  horaFin: string;
}

export interface SolicitudProveedorResponse {
  id: string;
  proveedorId: string;
  clienteNombre?: string | null;
  clienteTelefono?: string | null;
  servicioId: string;
  servicioNombre: string;
  servicioPrecio: number;
  servicioDuracionMinutos: number;
  fechaHoraInicio: string;
  fechaHoraFin: string;
  fechaContrapropuestaInicio: string | null;
  fechaContrapropuestaFin: string | null;
  notaContrapropuesta: string | null;
  direccionAtencion: string;
  barrio: string;
  informacionComplementaria: string | null;
  observaciones: string | null;
  estado: string;
  motivoCierre: string | null;
  motivoCancelacion?: string | null;
  canceladoPor?: string | null;
  fechaCancelacion?: string | null;
  fechaCompletada?: string | null;
  fechaCreacion: string;
  fechaUltimaActualizacion: string;
  observacionesCierre?: string | null;
}

export interface PaginaAgendaProveedor {
  contenido: SolicitudProveedorResponse[];
  pagina: number;
  tamano: number;
  totalElementos: number;
  totalPaginas: number;
}

export interface CancelarSolicitudRequest {
  motivo: string;
}

