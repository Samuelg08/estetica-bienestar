export interface ProveedorDisponible {
    usuarioId: string;
    nombreCompleto: string;
    tituloProfesional: string;
    aniosExperiencia: number;
    serviciosActivos: number;
}

export interface ServicioExploracion {
    id: string;
    nombre: string;
    categoria: string;
    descripcion: string | null;
    duracionMinutos: number;
    precio: number;
    proveedorId: string;
    proveedorNombre: string;
    proveedorTitulo: string;
    proveedorAniosExperiencia: number;
    imagenPortadaUrl: string | null;
    zonasCobertura: string[];
}
