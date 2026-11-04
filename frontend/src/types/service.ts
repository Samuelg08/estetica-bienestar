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
    proveedorId?: string;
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
    proveedorId?: string;
}

export type TipoMultimedia = 'F' | 'V';

export interface InsumoRequest {
    nombre: string;
}

export interface InsumoResponse {
    id: string;
    nombre: string;
}

export interface MultimediaRequest {
    url: string;
    tipo: TipoMultimedia;
    nombre: string;
}

export interface MultimediaResponse {
    id: string;
    url: string;
    tipo: TipoMultimedia;
    nombre: string;
}
