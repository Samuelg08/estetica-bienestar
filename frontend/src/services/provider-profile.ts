import type { PerfilProveedor, PerfilProveedorRequest } from '../types/provider-profile';

const API_BASE = import.meta.env.VITE_API_URL || (import.meta.env.DEV ? '/api' : 'http://localhost:8080/api');
const PERFIL_PROVEEDOR_URL = `${API_BASE}/providers/profile`;

function mensajeDeError(payload: unknown, fallback: string): string {
    if (typeof payload === 'object' && payload !== null && 'message' in payload && typeof payload.message === 'string') {
        return payload.message;
    }
    return fallback;
}

export async function consultarPerfilProveedor(accessToken: string): Promise<PerfilProveedor> {
    const response = await fetch(PERFIL_PROVEEDOR_URL, {
        headers: { Authorization: `Bearer ${accessToken}` }
    });
    const payload: unknown = await response.json().catch(() => null);

    if (!response.ok) throw new Error(mensajeDeError(payload, `No se pudo cargar el perfil (${response.status}).`));
    return payload as PerfilProveedor;
}

export async function actualizarPerfilProveedor(
    perfil: PerfilProveedorRequest,
    accessToken: string
): Promise<PerfilProveedor> {
    const response = await fetch(PERFIL_PROVEEDOR_URL, {
        method: 'PUT',
        headers: { 'Content-Type': 'application/json', Authorization: `Bearer ${accessToken}` },
        body: JSON.stringify(perfil)
    });
    const payload: unknown = await response.json().catch(() => null);

    if (!response.ok) throw new Error(mensajeDeError(payload, `No se pudo guardar el perfil (${response.status}).`));
    return payload as PerfilProveedor;
}
