export interface ClientProfileRequest {
    nombres: string;
    apellidos: string;
    telefono: string;
    direccionAtencion: string;
    barrioComuna: string;
}

export interface ClientProfileResponse {
    correo: string;
    nombres: string | null;
    apellidos: string | null;
    telefono: string | null;
    direccionAtencion: string | null;
    barrioComuna: string | null;
}
