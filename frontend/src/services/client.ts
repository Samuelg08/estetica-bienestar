import type { ClientProfileRequest, ClientProfileResponse } from '../types/client';

const API_BASE = import.meta.env.VITE_API_URL || (import.meta.env.DEV ? '/api' : 'http://localhost:8080/api');
const PERFIL_URL = `${API_BASE}/clients/profile`;

function mensajeDeError(payload: unknown, status: number): string {
    if (typeof payload === 'object' && payload !== null) {
        if ('errors' in payload && typeof payload.errors === 'object' && payload.errors !== null) {
            const detalles = Object.values(payload.errors as Record<string, unknown>)
                .filter((detalle): detalle is string => typeof detalle === 'string');
            if (detalles.length > 0) return detalles.join(' ');
        }
        if ('message' in payload && typeof payload.message === 'string') return payload.message;
    }
    return `No fue posible completar la solicitud (${status}).`;
}

function textoOpcional(origen: object, campo: string): string | null {
    const valor = (origen as Record<string, unknown>)[campo];
    return typeof valor === 'string' ? valor : null;
}

function aPerfil(payload: unknown): ClientProfileResponse {
    if (typeof payload !== 'object' || payload === null || !('correo' in payload) || typeof payload.correo !== 'string') {
        throw new Error('El servidor devolvió un perfil inválido.');
    }
    return {
        correo: payload.correo,
        nombreCompleto: textoOpcional(payload, 'nombreCompleto'),
        telefono: textoOpcional(payload, 'telefono'),
        direccionAtencion: textoOpcional(payload, 'direccionAtencion'),
        barrioComuna: textoOpcional(payload, 'barrioComuna')
    };
}

export async function consultarPerfil(accessToken: string): Promise<ClientProfileResponse> {
    const response = await fetch(PERFIL_URL, {
        headers: { Authorization: `Bearer ${accessToken}` }
    });
    const payload: unknown = await response.json().catch(() => null);

    if (!response.ok) throw new Error(mensajeDeError(payload, response.status));
    return aPerfil(payload);
}

export async function actualizarPerfil(perfil: ClientProfileRequest, accessToken: string): Promise<ClientProfileResponse> {
    const response = await fetch(PERFIL_URL, {
        method: 'PUT',
        headers: {
            'Content-Type': 'application/json',
            Authorization: `Bearer ${accessToken}`
        },
        body: JSON.stringify(perfil)
    });
    const payload: unknown = await response.json().catch(() => null);

    if (!response.ok) throw new Error(mensajeDeError(payload, response.status));
    return aPerfil(payload);
}
