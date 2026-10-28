export type CategoriaServicio =
    | 'Masajes Corporales'
    | 'Cuidado Facial'
    | 'Manicura & Pedicura'
    | 'Depilación'
    | 'Terapias Holísticas';

export type EstadoServicio = 'ACTIVO' | 'INACTIVO';

export interface ServicioRequest {
    nombre: string;
    categoria: CategoriaServicio;
    descripcion?: string;
    duracionMinutos: number;
    precio: number;
    estado: EstadoServicio;
}

export interface ServicioResponse {
    id: string;
    nombre: string;
    categoria: CategoriaServicio;
    descripcion: string | null;
    duracionMinutos: number;
    precio: number;
    estado: EstadoServicio;
    proveedorId: string;
}

export interface CambioEstadoServicioRequest {
    estado: EstadoServicio;
}
