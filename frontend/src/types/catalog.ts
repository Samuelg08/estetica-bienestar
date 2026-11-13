import type { ServicioExploracion } from './exploracion';
import type { InsumoResponse, MultimediaResponse } from './service';

export interface DetalleServicioPublico {
    id: string;
    servicioId: string;
    nombre: string;
    categoria: string;
    descripcion: string | null;
    duracionMinutos: number;
    precio: number;
    proveedorId: string;
    proveedorNombre: string;
    proveedorTitulo: string;
    aniosExperiencia: number;
    telefono: string | null;
    descripcionProfesional: string | null;
    especialidades: string | null;
    zonasCobertura: string[];
    multimedia: MultimediaResponse[];
    insumos: InsumoResponse[];
}

export interface DetalleProveedorPublico {
    id: string;
    proveedorId: string;
    nombreCompleto: string;
    tituloProfesional: string;
    aniosExperiencia: number;
    telefono: string | null;
    descripcionProfesional: string | null;
    especialidades: string | null;
    zonasCobertura: string[];
    catalogoDisponible: ServicioExploracion[];
}
