import type {
    CambioEstadoServicioRequest,
    EstadoServicio,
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
    const response = await fetch(SERVICIOS_URL, {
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
    const response = await fetch(`${SERVICIOS_URL}/me`, {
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
    const response = await fetch(`${SERVICIOS_URL}/${encodeURIComponent(id)}`, {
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
    const response = await fetch(`${SERVICIOS_URL}/${encodeURIComponent(id)}`, {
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
    const response = await fetch(`${SERVICIOS_URL}/${encodeURIComponent(id)}/status`, {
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
