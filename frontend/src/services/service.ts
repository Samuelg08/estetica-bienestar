import { fetchConAuth } from '../lib/http';
import type {
    CambioEstadoServicioRequest,
    EstadoServicio,
    InsumoRequest,
    InsumoResponse,
    MultimediaRequest,
    MultimediaResponse,
    ServicioRequest,
    ServicioResponse
} from '../types/service';

const API_BASE = import.meta.env.VITE_API_URL || (import.meta.env.DEV ? '/api' : 'http://localhost:8080/api');
const SERVICIOS_URL = `${API_BASE}/services`;

function extraerMensajeError(payload: unknown, fallback: string): string {
    if (typeof payload !== 'object' || payload === null || !('message' in payload) || typeof payload.message !== 'string') {
        return fallback;
    }

    const message = payload.message;
    if ('errors' in payload && typeof payload.errors === 'object' && payload.errors !== null) {
        const detalles = Object.values(payload.errors)
            .filter((error): error is string => typeof error === 'string');
        if (detalles.length > 0) {
            return `${message}: ${detalles.join('. ')}`;
        }
    }

    return message;
}

export async function crearServicio(servicio: ServicioRequest, token: string): Promise<ServicioResponse> {
    const response = await fetchConAuth(SERVICIOS_URL, {
        method: 'POST',
        headers: {
            'Content-Type': 'application/json',
            'Authorization': `Bearer ${token}`
        },
        body: JSON.stringify(servicio)
    });
    const payload: unknown = await response.json().catch(() => null);

    if (!response.ok) {
        throw new Error(extraerMensajeError(payload, `Error al crear el servicio (${response.status})`));
    }

    return payload as ServicioResponse;
}

export async function listarMisServicios(token: string): Promise<ServicioResponse[]> {
    const response = await fetchConAuth(`${SERVICIOS_URL}/me`, {
        method: 'GET',
        headers: {
            'Authorization': `Bearer ${token}`
        }
    });
    const payload: unknown = await response.json().catch(() => null);

    if (!response.ok) {
        throw new Error(extraerMensajeError(payload, `Error al consultar tus servicios (${response.status})`));
    }

    return Array.isArray(payload) ? (payload as ServicioResponse[]) : [];
}

export async function consultarServicioPropio(id: string, token: string): Promise<ServicioResponse> {
    const response = await fetchConAuth(`${SERVICIOS_URL}/${encodeURIComponent(id)}`, {
        method: 'GET',
        headers: {
            'Authorization': `Bearer ${token}`
        }
    });
    const payload: unknown = await response.json().catch(() => null);

    if (!response.ok) {
        throw new Error(extraerMensajeError(payload, `Error al consultar el servicio (${response.status})`));
    }

    return payload as ServicioResponse;
}

export async function actualizarServicio(id: string, servicio: ServicioRequest, token: string): Promise<ServicioResponse> {
    const response = await fetchConAuth(`${SERVICIOS_URL}/${encodeURIComponent(id)}`, {
        method: 'PUT',
        headers: {
            'Content-Type': 'application/json',
            'Authorization': `Bearer ${token}`
        },
        body: JSON.stringify(servicio)
    });
    const payload: unknown = await response.json().catch(() => null);

    if (!response.ok) {
        throw new Error(extraerMensajeError(payload, `Error al actualizar el servicio (${response.status})`));
    }

    return payload as ServicioResponse;
}

export async function cambiarEstadoServicio(id: string, estado: EstadoServicio, token: string): Promise<ServicioResponse> {
    const body: CambioEstadoServicioRequest = { estado };
    const response = await fetchConAuth(`${SERVICIOS_URL}/${encodeURIComponent(id)}/status`, {
        method: 'PATCH',
        headers: {
            'Content-Type': 'application/json',
            'Authorization': `Bearer ${token}`
        },
        body: JSON.stringify(body)
    });
    const payload: unknown = await response.json().catch(() => null);

    if (!response.ok) {
        throw new Error(extraerMensajeError(payload, `Error al cambiar el estado del servicio (${response.status})`));
    }

    return payload as ServicioResponse;
}

async function solicitarContenido<T>(url: string, token: string, method = 'GET', body?: unknown): Promise<T> {
    const response = await fetchConAuth(url, {
        method,
        headers: {
            ...(body === undefined ? {} : { 'Content-Type': 'application/json' }),
            'Authorization': `Bearer ${token}`
        },
        ...(body === undefined ? {} : { body: JSON.stringify(body) })
    });

    if (!response.ok) {
        const payload: unknown = await response.json().catch(() => null);
        throw new Error(extraerMensajeError(payload, `Error al gestionar el contenido (${response.status})`));
    }

    if (response.status === 204) {
        return undefined as T;
    }

    return await response.json() as T;
}

function contenidoUrl(servicioId: string, tipo: 'insumos' | 'multimedia'): string {
    return `${SERVICIOS_URL}/${encodeURIComponent(servicioId)}/${tipo}`;
}

export function listarInsumos(servicioId: string, token: string): Promise<InsumoResponse[]> {
    return solicitarContenido(contenidoUrl(servicioId, 'insumos'), token);
}

export function agregarInsumo(servicioId: string, insumo: InsumoRequest, token: string): Promise<InsumoResponse> {
    return solicitarContenido(contenidoUrl(servicioId, 'insumos'), token, 'POST', insumo);
}

export function eliminarInsumo(servicioId: string, insumoId: string, token: string): Promise<void> {
    return solicitarContenido(`${contenidoUrl(servicioId, 'insumos')}/${encodeURIComponent(insumoId)}`, token, 'DELETE');
}

export function listarMultimedia(servicioId: string, token: string): Promise<MultimediaResponse[]> {
    return solicitarContenido(contenidoUrl(servicioId, 'multimedia'), token);
}

export function agregarMultimedia(servicioId: string, multimedia: MultimediaRequest, token: string): Promise<MultimediaResponse> {
    return solicitarContenido(contenidoUrl(servicioId, 'multimedia'), token, 'POST', multimedia);
}

export function eliminarMultimedia(servicioId: string, multimediaId: string, token: string): Promise<void> {
    return solicitarContenido(`${contenidoUrl(servicioId, 'multimedia')}/${encodeURIComponent(multimediaId)}`, token, 'DELETE');
}

export function actualizarInsumo(servicioId: string, insumoId: string, insumo: InsumoRequest, token: string): Promise<InsumoResponse> {
    return solicitarContenido(`${contenidoUrl(servicioId, 'insumos')}/${encodeURIComponent(insumoId)}`, token, 'PUT', insumo);
}

export function actualizarMultimedia(servicioId: string, multimediaId: string, multimedia: MultimediaRequest, token: string): Promise<MultimediaResponse> {
    return solicitarContenido(`${contenidoUrl(servicioId, 'multimedia')}/${encodeURIComponent(multimediaId)}`, token, 'PUT', multimedia);
}

export function reordenarMultimedia(servicioId: string, ids: string[], token: string): Promise<MultimediaResponse[]> {
    return solicitarContenido(`${contenidoUrl(servicioId, 'multimedia')}/orden`, token, 'PUT', { ids });
}
