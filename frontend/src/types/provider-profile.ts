export interface PerfilProveedor {
  proveedorId: string;
  tituloProfesional: string;
  aniosExperiencia: number;
  descripcionProfesional: string | null;
  especialidades: string | null;
  zonasAtencion: ZonaAtencion[];
}

export interface PerfilProveedorRequest {
  tituloProfesional: string;
  aniosExperiencia: number;
  descripcionProfesional: string;
  especialidades: string;
  zonasAtencionIds: string[];
}

export interface ZonaAtencion {
  id: string;
  nombre: string;
}
