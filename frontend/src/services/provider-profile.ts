import type { PerfilProveedor, PerfilProveedorRequest, ZonaAtencion } from '../types/provider-profile';

const API_BASE = import.meta.env.VITE_API_URL || (import.meta.env.DEV ? '/api' : 'http://localhost:8080/api');
const PERFIL_URL = `${API_BASE}/providers/profile`;
const ZONAS_URL = `${PERFIL_URL}/zones`;

function esZonaAtencion(value: unknown): value is ZonaAtencion {
    return typeof value === 'object' && value !== null
        && 'id' in value && typeof value.id === 'string'
        && 'nombre' in value && typeof value.nombre === 'string';
}

function esPerfilProveedor(value: unknown): value is PerfilProveedor {
    return typeof value === 'object' && value !== null
        && 'proveedorId' in value && typeof value.proveedorId === 'string'
        && 'tituloProfesional' in value && typeof value.tituloProfesional === 'string'
        && 'aniosExperiencia' in value && typeof value.aniosExperiencia === 'number'
        && 'descripcionProfesional' in value
        && (typeof value.descripcionProfesional === 'string' || value.descripcionProfesional === null)
        && 'especialidades' in value
        && (typeof value.especialidades === 'string' || value.especialidades === null)
        && 'zonasAtencion' in value && Array.isArray(value.zonasAtencion)
        && value.zonasAtencion.every(esZonaAtencion);
}

async function leerZonas(response: Response): Promise<ZonaAtencion[]> {
    const payload: unknown = await response.json().catch(() => null);
    if (!response.ok) {
        const message = typeof payload === 'object' && payload !== null
            && 'message' in payload && typeof payload.message === 'string'
            ? payload.message
            : `No fue posible consultar las zonas (${response.status}).`;
        throw new Error(message);
    }
    if (!Array.isArray(payload) || !payload.every(esZonaAtencion)) {
        throw new Error('El servidor devolvió un catálogo de zonas con formato inválido.');
    }
    return payload;
}

async function leerPerfil(response: Response): Promise<PerfilProveedor> {
    const payload: unknown = await response.json().catch(() => null);
    if (!response.ok) {
        const message = typeof payload === 'object' && payload !== null
            && 'message' in payload && typeof payload.message === 'string'
            ? payload.message
            : `No fue posible consultar el perfil (${response.status}).`;
        throw new Error(message);
    }
    if (!esPerfilProveedor(payload)) {
        throw new Error('El servidor devolvió un perfil con formato inválido.');
    }
    return payload;
}

export async function consultarPerfilProveedor(token: string): Promise<PerfilProveedor> {
    const response = await fetch(PERFIL_URL, {
        headers: { Authorization: `Bearer ${token}` }
    });
    return leerPerfil(response);
}

export async function consultarZonasAtencion(token?: string): Promise<ZonaAtencion[]> {
    const headers: Record<string, string> = {};
    if (token) {
        headers.Authorization = `Bearer ${token}`;
    }
    const response = await fetch(ZONAS_URL, { headers });
    return leerZonas(response);
}

export async function consultarZonasAtencionPublicas(): Promise<ZonaAtencion[]> {
    return consultarZonasAtencion();
}

export async function actualizarPerfilProveedor(
    perfil: PerfilProveedorRequest,
    token: string
): Promise<PerfilProveedor> {
    const response = await fetch(PERFIL_URL, {
        method: 'PUT',
        headers: {
            'Content-Type': 'application/json',
            Authorization: `Bearer ${token}`
        },
        body: JSON.stringify(perfil)
    });
    return leerPerfil(response);
}
