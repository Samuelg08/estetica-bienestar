export interface ServicioRequest {
    nombre: string;
    categoria: string;
    descripcion: string;
    duracionMinutos: number;
    precio: number;
    proveedorId: string;
}

export interface ServicioResponse {
    id: string;
    nombre: string;
    categoria: string;
    descripcion: string;
    duracionMinutos: number;
    precio: number;
    estado: string;
    proveedorId: string;
}