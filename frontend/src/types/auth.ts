export type RolUsuario = 'CLIENTE' | 'PROVEEDOR';

export interface LoginRequest {
    correo: string;
    contrasena: string;
}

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

export interface RegistroRequest {
    correo: string;
    contrasena: string;
    rol: RolUsuario;
    nombreCompleto?: string;
    tituloProfesional?: string;
    aniosExperiencia?: number;
    telefono?: string;
}

export interface RegistroResponse {
    id: string;
    correo: string;
    rol: RolUsuario;
}
