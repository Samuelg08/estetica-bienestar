export interface PerfilProveedor {
  proveedorId: string;
  correo: string | null;
  nombres: string | null;
  apellidos: string | null;
  telefono: string | null;
  tituloProfesional: string;
  aniosExperiencia: number;
  descripcionProfesional: string | null;
  especialidades: string | null;
  zonasAtencion: ZonaAtencion[];
}

export interface PerfilProveedorRequest {
  nombres: string;
  apellidos: string;
  telefono: string;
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
