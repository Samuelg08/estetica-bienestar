import { fetchConAuth } from '../lib/http';
import type { ProveedorDisponible, ServicioExploracion } from '../types/exploracion';
const API_URL = import.meta.env.VITE_API_URL || (import.meta.env.DEV ? '/api' : 'http://localhost:8080/api');

async function leerRespuesta<T>(response: Response): Promise<T[]> {
    const payload = await response.json().catch(() => null);
    if (!response.ok) throw new Error(payload?.message || 'Error al cargar catálogo');
    return payload as T[];
}
export async function listarProveedoresDisponibles(token: string): Promise<ProveedorDisponible[]> {
    const res = await fetchConAuth(`${API_URL}/providers`, { headers: { Authorization: `Bearer ${token}` } });
    return leerRespuesta(res);
}
export async function buscarServicios(token: string, filtros: { nombre: string; categoria: string }, signal?: AbortSignal): Promise<ServicioExploracion[]> {
    const params = new URLSearchParams();
    if (filtros.nombre.trim()) params.set('nombre', filtros.nombre.trim());
    if (filtros.categoria) params.set('categoria', filtros.categoria);
    const query = params.toString();
    const res = await fetchConAuth(`${API_URL}/services${query ? `?${query}` : ''}`, { headers: { Authorization: `Bearer ${token}` }, signal });
    return leerRespuesta(res);
}

export async function listarCategorias(token: string): Promise<string[]> {
    const res = await fetchConAuth(`${API_URL}/catalog/categories`, { headers: { Authorization: `Bearer ${token}` } });
    return leerRespuesta(res);
}
