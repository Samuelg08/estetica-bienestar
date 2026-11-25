import { mensajeDeErrorApi } from '../lib/api-error';
import type { AuthResponse, RegistroRequest, RegistroResponse, UsuarioAutenticado } from '../types/auth';

const API_BASE = import.meta.env.VITE_API_URL || (import.meta.env.DEV ? '/api' : 'http://localhost:8080/api');
const AUTH_URL = `${API_BASE}/auth`;

function mensajeDeError(payload: unknown, status: number): string {
    return mensajeDeErrorApi(payload, `No fue posible completar la solicitud (${status}).`);
}

export async function restablecerPassword(token: string, nuevaContrasena: string): Promise<string> {
    const response = await fetch(`${API_BASE}/v1/auth/recuperacion-password/restablecer`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ token, nuevaContrasena })
    });
    const payload: unknown = await response.json().catch(() => null);

    if (!response.ok) throw new Error(mensajeDeError(payload, response.status));

    if (typeof payload === 'object' && payload !== null) {
        const mensaje = (payload as Record<string, unknown>).mensaje;
        if (typeof mensaje === 'string' && mensaje.trim()) return mensaje;
    }
    return 'Tu contraseña ha sido restablecida exitosamente.';
}

export async function iniciarSesion(correo: string, contrasena: string): Promise<AuthResponse> {
    const response = await fetch(`${AUTH_URL}/login`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ correo, contrasena })
    });
    const payload: unknown = await response.json().catch(() => null);

    if (!response.ok) throw new Error(mensajeDeError(payload, response.status));
    if (!esAuthResponse(payload)) throw new Error('El servidor devolvió una respuesta de acceso inválida.');
    return payload;
}

export async function registrarUsuario(registro: RegistroRequest): Promise<RegistroResponse> {
    const response = await fetch(`${AUTH_URL}/register`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(registro)
    });
    const payload: unknown = await response.json().catch(() => null);

    if (!response.ok) throw new Error(mensajeDeError(payload, response.status));
    if (!esRegistroResponse(payload)) throw new Error('El servidor devolvió una respuesta de registro inválida.');
    return payload;
}

export async function solicitarRecuperacion(correo: string): Promise<string> {
   const response = await fetch(`${API_BASE}/v1/auth/recuperacion-password/solicitar`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ correo })
    });
    const payload: unknown = await response.json().catch(() => null);

    if (!response.ok) throw new Error(mensajeDeError(payload, response.status));

    if (typeof payload === 'object' && payload !== null) {
        const mensaje = (payload as Record<string, unknown>).mensaje;
        if (typeof mensaje === 'string' && mensaje.trim()) return mensaje;
    }
    return 'Si el correo está registrado, recibirás un enlace de recuperación.';
}

export async function consultarSesion(accessToken: string): Promise<UsuarioAutenticado> {
    const response = await fetch(`${AUTH_URL}/me`, {
        headers: { Authorization: `Bearer ${accessToken}` }
    });
    const payload: unknown = await response.json().catch(() => null);

    if (!response.ok) throw new Error(mensajeDeError(payload, response.status));
    if (!esUsuarioAutenticado(payload)) throw new Error('El servidor devolvió una sesión inválida.');
    return payload;
}

export async function cerrarSesion(accessToken: string): Promise<void> {
    const response = await fetch(`${AUTH_URL}/logout`, {
        method: 'POST',
        headers: { Authorization: `Bearer ${accessToken}` }
    });
    if (response.status === 401) return;
    const payload: unknown = await response.json().catch(() => null);

    if (!response.ok) throw new Error(mensajeDeError(payload, response.status));
}

function esAuthResponse(value: unknown): value is AuthResponse {
    return esUsuarioAutenticado(value)
        && 'accessToken' in value
        && typeof value.accessToken === 'string'
        && 'tokenType' in value
        && value.tokenType === 'Bearer'
        && 'expiresIn' in value
        && typeof value.expiresIn === 'number';
}

function esRegistroResponse(value: unknown): value is RegistroResponse {
    return typeof value === 'object' && value !== null
        && 'id' in value && typeof value.id === 'string'
        && 'correo' in value && typeof value.correo === 'string'
        && 'rol' in value && (value.rol === 'CLIENTE' || value.rol === 'PROVEEDOR');
}

function esUsuarioAutenticado(value: unknown): value is UsuarioAutenticado {
    return typeof value === 'object'
        && value !== null
        && 'id' in value
        && typeof value.id === 'string'
        && 'correo' in value
        && typeof value.correo === 'string'
        && 'rol' in value
        && (value.rol === 'CLIENTE' || value.rol === 'PROVEEDOR')
        && (!('nombre' in value) || value.nombre === null || typeof value.nombre === 'string')
        && (!('apellido' in value) || value.apellido === null || typeof value.apellido === 'string');
}

export async function cambiarContrasena(accessToken: string, contrasenaActual: string, nuevaContrasena: string): Promise<AuthResponse> {
    const response = await fetch(`${AUTH_URL}/password`, {
        method: 'PATCH',
        headers: {
            'Content-Type': 'application/json',
            Authorization: `Bearer ${accessToken}`
        },
        body: JSON.stringify({ contrasenaActual, nuevaContrasena })
    });
    const payload: unknown = await response.json().catch(() => null);

    if (!response.ok) throw new Error(mensajeDeError(payload, response.status));
    if (!esAuthResponse(payload)) throw new Error('El servidor devolvió una respuesta inválida.');
    return payload;
}
