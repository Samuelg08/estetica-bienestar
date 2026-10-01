export interface ServicioRequest {
    nombre: string;
    categoria: string;
    descripcion?: string;
    duracionMinutos: number;
    precio: number;
    estado: EstadoServicio;
}

export type EstadoServicio = 'ACTIVO' | 'INACTIVO';

export interface ServicioResponse {
    id: string;
    nombre: string;
    categoria: string;
    descripcion: string | null;
    duracionMinutos: number;
    precio: number;
    estado: EstadoServicio;
    proveedorId: string;
}
