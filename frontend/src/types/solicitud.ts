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
  servicioId: string;
  servicioNombre: string;
  servicioPrecio: number;
  servicioDuracionMinutos: number;
  fechaHoraInicio: string;
  fechaHoraFin: string;
  direccionAtencion: string;
  barrio: string;
  informacionComplementaria: string | null;
  observaciones: string | null;
  estado: string;
  zonasAtencionProveedor?: string[];
  notaOrientativaZona?: string | null;
  fechaCreacion: string;
  fechaUltimaActualizacion: string;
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

export interface SolicitudProveedorResponse {
  id: string;
  servicioNombre: string;
  servicioPrecio: number;
  servicioDuracionMinutos: number;
  fechaHoraInicio: string;
  fechaHoraFin: string;
  direccionAtencion: string;
  barrio: string;
  informacionComplementaria: string | null;
  observaciones: string | null;
  estado: string;
  motivoCierre: string | null;
  fechaCreacion: string;
  fechaUltimaActualizacion: string;
}
