import { fetchConAuth } from '../lib/http';
import type { DetalleProveedorPublico, DetalleServicioPublico } from '../types/catalog';

const API_URL = import.meta.env.VITE_API_URL || (import.meta.env.DEV ? '/api' : 'http://localhost:8080/api');

export class RecursoNoEncontradoError extends Error {
    constructor(message: string) {
        super(message);
        this.name = 'RecursoNoEncontradoError';
    }
}

export class SesionNoAutenticadaError extends Error {
    constructor(message: string) {
        super(message);
        this.name = 'SesionNoAutenticadaError';
    }
}

function extraerMensajeError(payload: unknown, respaldo: string): string {
    if (typeof payload === 'object' && payload !== null) {
        const datos = payload as Record<string, unknown>;
        for (const clave of ['message', 'mensaje']) {
            const valor = datos[clave];
            if (typeof valor === 'string' && valor.trim()) {
                return valor.trim();
            }
        }
    }
    return respaldo;
}

function esIdentificadorInvalidoParaRuta(id: string): boolean {
    const limpio = id.trim();
    return !limpio || limpio.includes('/') || limpio.includes('\\');
}

export async function obtenerDetalleServicio(
    id: string,
    token: string,
    signal?: AbortSignal
): Promise<DetalleServicioPublico> {
    if (esIdentificadorInvalidoParaRuta(id)) {
        throw new RecursoNoEncontradoError('El servicio solicitado no fue encontrado.');
    }
    const response = await fetchConAuth(`${API_URL}/catalog/services/${encodeURIComponent(id.trim())}`, {
        headers: { Authorization: `Bearer ${token}` },
        signal
    });
    const payload: unknown = await response.json().catch(() => null);
    if (response.status === 404) {
        throw new RecursoNoEncontradoError(
            extraerMensajeError(payload, 'El servicio solicitado no fue encontrado.')
        );
    }
    if (response.status === 401) {
        throw new SesionNoAutenticadaError(
            extraerMensajeError(payload, 'Debes iniciar sesión para consultar el detalle del servicio.')
        );
    }
    if (!response.ok) {
        throw new Error(extraerMensajeError(payload, `No fue posible cargar el detalle del servicio (${response.status}).`));
    }
    return payload as DetalleServicioPublico;
}

export async function obtenerPerfilProveedor(
    id: string,
    token: string,
    signal?: AbortSignal
): Promise<DetalleProveedorPublico> {
    if (esIdentificadorInvalidoParaRuta(id)) {
        throw new RecursoNoEncontradoError('El proveedor solicitado no fue encontrado.');
    }
    const response = await fetchConAuth(`${API_URL}/catalog/providers/${encodeURIComponent(id.trim())}`, {
        headers: { Authorization: `Bearer ${token}` },
        signal
    });
    const payload: unknown = await response.json().catch(() => null);
    if (response.status === 404) {
        throw new RecursoNoEncontradoError(
            extraerMensajeError(payload, 'El proveedor solicitado no fue encontrado.')
        );
    }
    if (response.status === 401) {
        throw new SesionNoAutenticadaError(
            extraerMensajeError(payload, 'Debes iniciar sesión para consultar el perfil del proveedor.')
        );
    }
    if (!response.ok) {
        throw new Error(extraerMensajeError(payload, `No fue posible cargar el perfil del proveedor (${response.status}).`));
    }
    return payload as DetalleProveedorPublico;
}
