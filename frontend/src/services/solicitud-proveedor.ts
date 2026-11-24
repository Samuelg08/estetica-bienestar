import type { SolicitudProveedorResponse } from '../types/solicitud';

const API_BASE = import.meta.env.VITE_API_URL || (import.meta.env.DEV ? '/api' : 'http://localhost:8080/api');
const SOLICITUDES_PROVEEDOR_URL = `${API_BASE}/proveedor/solicitudes`;

async function leerRespuesta<T>(response: Response, mensajePorDefecto: string): Promise<T> {
  const payload: unknown = await response.json().catch(() => null);

  if (!response.ok) {
    const mensaje =
      typeof payload === 'object' && payload !== null && 'message' in payload && payload.message
        ? String(payload.message)
        : `${mensajePorDefecto} (${response.status})`;
    throw new Error(mensaje);
  }

  return payload as T;
}

export async function obtenerSolicitudesRecibidas(token: string): Promise<SolicitudProveedorResponse[]> {
  const response = await fetch(SOLICITUDES_PROVEEDOR_URL, {
    headers: { Authorization: `Bearer ${token}` }
  });
  const solicitudes = await leerRespuesta<SolicitudProveedorResponse[] | null>(
    response,
    'Error al consultar las solicitudes recibidas'
  );
  return solicitudes ?? [];
}

export async function obtenerSolicitudRecibida(id: string, token: string): Promise<SolicitudProveedorResponse> {
  const response = await fetch(`${SOLICITUDES_PROVEEDOR_URL}/${encodeURIComponent(id)}`, {
    headers: { Authorization: `Bearer ${token}` }
  });
  return leerRespuesta<SolicitudProveedorResponse>(response, 'Error al consultar la solicitud');
}

async function enviarRespuesta(
  id: string,
  token: string,
  accion: 'aceptar' | 'rechazar' | 'proponer',
  cuerpo?: { motivoRechazo: string } | { nuevaFechaHora: string; nota?: string }
): Promise<void> {
  const accionApi = accion === 'proponer' ? 'contrapropuesta' : accion;
  const response = await fetch(`${API_BASE}/solicitudes/${encodeURIComponent(id)}/${accionApi}`, {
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
