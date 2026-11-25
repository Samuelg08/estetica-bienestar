export type RolUsuario = 'CLIENTE' | 'PROVEEDOR';

export interface UsuarioAutenticado {
    id: string;
    correo: string;
    nombre: string | null;
    apellido: string | null;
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

export interface RegistroRequest {
    correo: string;
    contrasena: string;
    rol: RolUsuario;
    nombre: string;
    apellido: string;
    telefono?: string;
    direccionPrincipal?: string;
    zonasAtencionIds?: string[];
    descripcionPerfil?: string;
}

export interface RegistroResponse {
    id: string;
    correo: string;
    rol: RolUsuario;
}
