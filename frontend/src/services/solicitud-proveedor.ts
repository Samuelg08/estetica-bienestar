import { fetchConAuth } from '../lib/http';
import type { PaginaAgendaProveedor, SlotHorario, SolicitudProveedorResponse, SolicitudServicioResponse } from '../types/solicitud';

const API_BASE = import.meta.env.VITE_API_URL || (import.meta.env.DEV ? '/api' : 'http://localhost:8080/api');
const SOLICITUDES_PROVEEDOR_URL = `${API_BASE}/proveedor/solicitudes`;

async function leerRespuesta<T>(response: Response, mensajePorDefecto: string): Promise<T> {
  const payload: unknown = await response.json().catch(() => null);

  if (!response.ok) {
    let mensaje = `${mensajePorDefecto} (${response.status})`;
    if (typeof payload === 'object' && payload !== null) {
      if ('errors' in payload && payload.errors && typeof payload.errors === 'object') {
        const errorsObj = payload.errors as Record<string, string>;
        const detalles = Object.values(errorsObj).join('. ');
        if (detalles) {
          mensaje = detalles;
        }
      } else if ('message' in payload && payload.message) {
        mensaje = String(payload.message);
      }
    }
    throw new Error(mensaje);
  }

  return payload as T;
}

export async function obtenerSolicitudesRecibidas(token: string): Promise<SolicitudProveedorResponse[]> {
  const response = await fetchConAuth(SOLICITUDES_PROVEEDOR_URL, {
    headers: { Authorization: `Bearer ${token}` }
  });
  const solicitudes = await leerRespuesta<SolicitudProveedorResponse[] | null>(
    response,
    'Error al consultar las solicitudes recibidas'
  );
  return solicitudes ?? [];
}

export async function obtenerSolicitudRecibida(id: string, token: string): Promise<SolicitudProveedorResponse> {
  const response = await fetchConAuth(`${SOLICITUDES_PROVEEDOR_URL}/${encodeURIComponent(id)}`, {
    headers: { Authorization: `Bearer ${token}` }
  });
  return leerRespuesta<SolicitudProveedorResponse>(response, 'Error al consultar la solicitud');
}

export async function obtenerSlotsContrapropuesta(
  solicitudId: string,
  fecha: string,
  token: string
): Promise<SlotHorario[]> {
  const params = new URLSearchParams({ fecha });
  const response = await fetchConAuth(
    `${API_BASE}/solicitudes/${encodeURIComponent(solicitudId)}/slots-contrapropuesta?${params.toString()}`,
    { headers: { Authorization: `Bearer ${token}` } }
  );
  return leerRespuesta<SlotHorario[]>(response, 'Error al consultar bloques para la contrapropuesta');
}

export async function obtenerFechasDisponiblesContrapropuesta(
  solicitudId: string,
  desde: string,
  hasta: string,
  token: string
): Promise<string[]> {
  const params = new URLSearchParams({ desde, hasta });
  const response = await fetchConAuth(
    `${API_BASE}/solicitudes/${encodeURIComponent(solicitudId)}/fechas-disponibles-contrapropuesta?${params.toString()}`,
    { headers: { Authorization: `Bearer ${token}` } }
  );
  const resultado = await leerRespuesta<{ fechasDisponibles: string[] }>(
    response,
    'Error al consultar fechas disponibles para la contrapropuesta'
  );
  return resultado.fechasDisponibles;
}

export async function obtenerAgendaProveedor(
  token: string,
  pagina: number,
  desde: string,
  hasta: string
): Promise<PaginaAgendaProveedor> {
  const parametros = new URLSearchParams({ pagina: String(pagina), tamano: '20' });
  if (desde) parametros.set('desde', desde);
  if (hasta) parametros.set('hasta', hasta);
  const response = await fetchConAuth(`${SOLICITUDES_PROVEEDOR_URL}/agenda?${parametros.toString()}`, {
    headers: { Authorization: `Bearer ${token}` }
  });
  return leerRespuesta<PaginaAgendaProveedor>(response, 'Error al consultar la agenda');
}

async function enviarRespuesta(
  id: string,
  token: string,
  accion: 'aceptar' | 'rechazar' | 'proponer',
  cuerpo?: { motivoRechazo: string } | { nuevaFechaHora: string; nota?: string }
): Promise<void> {
  const accionApi = accion === 'proponer' ? 'contrapropuesta' : accion;
  const response = await fetchConAuth(`${API_BASE}/solicitudes/${encodeURIComponent(id)}/${accionApi}`, {
    method: 'PATCH',
    headers: {
      Authorization: `Bearer ${token}`,
      ...(cuerpo ? { 'Content-Type': 'application/json' } : {})
    },
    ...(cuerpo ? { body: JSON.stringify(cuerpo) } : {})
  });
  await leerRespuesta<unknown>(response, 'No se pudo actualizar la solicitud');
}

export function aceptarSolicitud(id: string, token: string): Promise<void> {
  return enviarRespuesta(id, token, 'aceptar');
}

export function rechazarSolicitud(id: string, token: string, motivoRechazo: string): Promise<void> {
  return enviarRespuesta(id, token, 'rechazar', { motivoRechazo });
}

export function proponerHorario(
  id: string,
  token: string,
  nuevaFechaHora: string,
  nota?: string
): Promise<void> {
  return enviarRespuesta(id, token, 'proponer', { nuevaFechaHora, ...(nota?.trim() ? { nota: nota.trim() } : {}) });
}

export async function completarSolicitud(
  id: string,
  token: string
): Promise<SolicitudServicioResponse> {
  const response = await fetchConAuth(`${API_BASE}/solicitudes/${encodeURIComponent(id)}/completar`, {
    method: 'PATCH',
    headers: {
      Authorization: `Bearer ${token}`
    }
  });
  return leerRespuesta<SolicitudServicioResponse>(response, 'No se pudo marcar la reserva como completada');
}
