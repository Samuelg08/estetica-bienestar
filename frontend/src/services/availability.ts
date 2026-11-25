import { fetchConAuth } from '../lib/http';
import type { Disponibilidad, DisponibilidadRequest, DiaSemana, TipoDisponibilidad } from '../types/availability';

const API_BASE = import.meta.env.VITE_API_URL || (import.meta.env.DEV ? '/api' : 'http://localhost:8080/api');
const AVAILABILITY_URL = `${API_BASE}/providers/availability`;

const diasSemana: readonly DiaSemana[] = [
  'LUNES', 'MARTES', 'MIERCOLES', 'JUEVES', 'VIERNES', 'SABADO', 'DOMINGO'
];

function esDisponibilidad(value: unknown): value is Disponibilidad {
  if (typeof value !== 'object' || value === null || !('id' in value) || typeof value.id !== 'string'
    || !('tipo' in value) || (value.tipo !== 'DISPONIBLE' && value.tipo !== 'NO_DISPONIBLE')) {
    return false;
  }

  const diaValido = 'diaSemana' in value
    && (value.diaSemana === null || (typeof value.diaSemana === 'string' && diasSemana.includes(value.diaSemana as DiaSemana)));
  const horaInicioValida = 'horaInicio' in value && (typeof value.horaInicio === 'string' || value.horaInicio === null);
  const horaFinValida = 'horaFin' in value && (typeof value.horaFin === 'string' || value.horaFin === null);
  const fechaInicioValida = 'fechaInicio' in value && (typeof value.fechaInicio === 'string' || value.fechaInicio === null);
  const fechaFinValida = 'fechaFin' in value && (typeof value.fechaFin === 'string' || value.fechaFin === null);

  return diaValido && horaInicioValida && horaFinValida && fechaInicioValida && fechaFinValida;
}

async function mensajeError(response: Response): Promise<string> {
  const payload: unknown = await response.json().catch(() => null);
  if (typeof payload === 'object' && payload !== null) {
    const record = payload as Record<string, unknown>;
    const message = record.message ?? record.mensaje;
    if (typeof message === 'string' && message.trim()) return message;
  }
  return `No fue posible gestionar la disponibilidad (${response.status}).`;
}

async function enviarSolicitud(response: Response): Promise<Disponibilidad | null> {
  if (!response.ok) throw new Error(await mensajeError(response));
  if (response.status === 204) return null;
  const payload: unknown = await response.json().catch(() => null);
  if (!esDisponibilidad(payload)) throw new Error('El servidor devolvió una disponibilidad con formato inválido.');
  return payload;
}

export async function consultarDisponibilidad(token: string): Promise<Disponibilidad[]> {
  const response = await fetchConAuth(AVAILABILITY_URL, {
    headers: { Authorization: `Bearer ${token}` }
  });
  if (!response.ok) throw new Error(await mensajeError(response));
  const payload: unknown = await response.json().catch(() => null);
  if (!Array.isArray(payload) || !payload.every(esDisponibilidad)) {
    throw new Error('El servidor devolvió una lista de disponibilidad con formato inválido.');
  }
  return payload;
}

export async function crearDisponibilidad(token: string, request: DisponibilidadRequest): Promise<Disponibilidad> {
  const response = await fetchConAuth(AVAILABILITY_URL, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json', Authorization: `Bearer ${token}` },
    body: JSON.stringify(request)
  });
  const result = await enviarSolicitud(response);
  if (!result) throw new Error('El servidor no devolvió la disponibilidad creada.');
  return result;
}

export async function actualizarDisponibilidad(
  token: string,
  id: string,
  request: DisponibilidadRequest
): Promise<Disponibilidad> {
  const response = await fetchConAuth(`${AVAILABILITY_URL}/${encodeURIComponent(id)}`, {
    method: 'PUT',
    headers: { 'Content-Type': 'application/json', Authorization: `Bearer ${token}` },
    body: JSON.stringify(request)
  });
  const result = await enviarSolicitud(response);
  if (!result) throw new Error('El servidor no devolvió la disponibilidad actualizada.');
  return result;
}

export async function eliminarDisponibilidad(token: string, id: string): Promise<void> {
  const response = await fetchConAuth(`${AVAILABILITY_URL}/${encodeURIComponent(id)}`, {
    method: 'DELETE',
    headers: { Authorization: `Bearer ${token}` }
  });
  await enviarSolicitud(response);
}

export function nombreTipoDisponibilidad(tipo: TipoDisponibilidad): string {
  return tipo === 'DISPONIBLE' ? 'Horario de atención' : 'Periodo no disponible';
}
