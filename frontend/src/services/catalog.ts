import type { DetalleServicioPublico } from '../types/catalog';
const API_URL = import.meta.env.VITE_API_URL || (import.meta.env.DEV ? '/api' : 'http://localhost:8080/api');
export async function obtenerDetalleServicio(id: string, token: string): Promise<DetalleServicioPublico> {
    const response = await fetch(`${API_URL}/catalog/services/${id}`, { headers: { Authorization: `Bearer ${token}` } });
    if (!response.ok) throw new Error(`No fue posible cargar el detalle del servicio (${response.status}).`);
    return await response.json();
}
