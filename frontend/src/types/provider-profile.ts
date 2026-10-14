export interface PerfilProveedor {
  proveedorId: string;
  descripcionProfesional: string | null;
  experienciaAnios: number | null;
  especialidades: string | null;
  zonasAtencion: string[];
}

export interface PerfilProveedorRequest {
  descripcionProfesional: string;
  experienciaAnios: number | null;
  especialidades: string;
  zonasAtencion: string[];
}
