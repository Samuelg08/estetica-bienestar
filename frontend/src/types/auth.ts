export type RolUsuario = 'CLIENTE' | 'PROVEEDOR';

export interface UsuarioAutenticado {
    id: string;
    correo: string;
    rol: RolUsuario;
}

export interface AuthResponse extends UsuarioAutenticado {
    accessToken: string;
    tokenType: 'Bearer';
    expiresIn: number;
}

export interface SesionActiva {
    accessToken: string;
    usuario: UsuarioAutenticado;
}

/**
 * Campos que exige el backend en el registro:
 * - Todos los roles: nombre y apellido.
 * - CLIENTE: direccionPrincipal.
 * - PROVEEDOR: telefono y zonaAtencion (descripcionPerfil es opcional).
 */
export interface RegistroRequest {
    correo: string;
    contrasena: string;
    rol: RolUsuario;
    nombre: string;
    apellido: string;
    telefono?: string;
    direccionPrincipal?: string;
    zonaAtencion?: string;
    zonasAtencionIds?: string[];
    descripcionPerfil?: string;
}

export interface RegistroResponse {
    id: string;
    correo: string;
    rol: RolUsuario;
}
