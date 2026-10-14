import type { ServicioRequest, ServicioResponse } from '../types/service';

const API_BASE = import.meta.env.VITE_API_URL || (import.meta.env.DEV ? '/api' : 'http://localhost:8080/api');
const SERVICIOS_URL = `${API_BASE}/services`;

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
        const message = typeof payload === 'object' && payload !== null && 'message' in payload
            ? String(payload.message)
            : `Error al crear el servicio (${response.status})`;
        throw new Error(message);
    }

    return payload as ServicioResponse;
}
