import type {
  Disponibilidad,
  ProveedorResumen,
  SolicitudServicioRequest,
  SolicitudServicioResponse
} from '../types/solicitud';

const API_BASE = import.meta.env.VITE_API_URL || (import.meta.env.DEV ? '/api' : 'http://localhost:8080/api');
const SOLICITUDES_URL = `${API_BASE}/solicitudes`;

export async function crearSolicitud(
  solicitud: SolicitudServicioRequest,
  token: string
): Promise<SolicitudServicioResponse> {
  const response = await fetch(SOLICITUDES_URL, {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
      Authorization: `Bearer ${token}`
    },
    body: JSON.stringify(solicitud)
  });

  const payload: unknown = await response.json().catch(() => null);

  if (!response.ok) {
    let mensaje = `Error al registrar la solicitud (${response.status})`;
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

  return payload as SolicitudServicioResponse;
}

export async function obtenerProveedores(token: string): Promise<ProveedorResumen[]> {
  const response = await fetch(`${SOLICITUDES_URL}/proveedores`, {
    headers: {
      Authorization: `Bearer ${token}`
    }
  });

  const payload: unknown = await response.json().catch(() => null);
  if (!response.ok) {
    const message = typeof payload === 'object' && payload !== null && 'message' in payload
      ? String(payload.message)
      : `Error al obtener proveedores (${response.status})`;
    throw new Error(message);
  }

  return (payload as ProveedorResumen[]) || [];
}

export async function obtenerDisponibilidadProveedor(
  proveedorId: string,
  token: string
): Promise<Disponibilidad[]> {
  const response = await fetch(`${SOLICITUDES_URL}/proveedores/${encodeURIComponent(proveedorId)}/disponibilidad`, {
    headers: {
      Authorization: `Bearer ${token}`
    }
  });

  const payload: unknown = await response.json().catch(() => null);
  if (!response.ok) {
    const message = typeof payload === 'object' && payload !== null && 'message' in payload
      ? String(payload.message)
      : `Error al consultar disponibilidad (${response.status})`;
    throw new Error(message);
  }

  return (payload as Disponibilidad[]) || [];
}

export async function obtenerMisSolicitudes(token: string): Promise<SolicitudServicioResponse[]> {
  const response = await fetch(SOLICITUDES_URL, {
    headers: {
      Authorization: `Bearer ${token}`
    }
  });

  const payload: unknown = await response.json().catch(() => null);
  if (!response.ok) {
    const message = typeof payload === 'object' && payload !== null && 'message' in payload
      ? String(payload.message)
      : `Error al consultar solicitudes (${response.status})`;
    throw new Error(message);
  }

  return (payload as SolicitudServicioResponse[]) || [];
}
