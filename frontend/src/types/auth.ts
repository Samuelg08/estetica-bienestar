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
