export interface ClientProfileRequest {
    nombreCompleto: string;
    telefono: string;
    direccionAtencion: string;
    barrioComuna: string;
}

export interface ClientProfileResponse {
    correo: string;
    nombreCompleto: string | null;
    telefono: string | null;
    direccionAtencion: string | null;
    barrioComuna: string | null;
}
