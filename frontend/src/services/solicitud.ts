import { fetchConAuth } from '../lib/http';
import type {
  CancelarSolicitudRequest,
  Disponibilidad,
  FiltroSolicitudes,
  PaginaResponse,
  ProveedorResumen,
  SlotHorario,
  SolicitudServicioRequest,
  SolicitudServicioResponse
} from '../types/solicitud';

const API_BASE = import.meta.env.VITE_API_URL || (import.meta.env.DEV ? '/api' : 'http://localhost:8080/api');
const SOLICITUDES_URL = `${API_BASE}/solicitudes`;

export async function crearSolicitud(
  solicitud: SolicitudServicioRequest,
  token: string
): Promise<SolicitudServicioResponse> {
  const response = await fetchConAuth(SOLICITUDES_URL, {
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
  const response = await fetchConAuth(`${SOLICITUDES_URL}/proveedores`, {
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
  token: string,
  signal?: AbortSignal
): Promise<Disponibilidad[]> {
  const response = await fetchConAuth(`${SOLICITUDES_URL}/proveedores/${encodeURIComponent(proveedorId)}/disponibilidad`, {
    headers: {
      Authorization: `Bearer ${token}`
    },
    signal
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

export async function obtenerSlotsDisponibles(
  proveedorId: string,
  servicioId: string,
  fecha: string,
  token: string
): Promise<SlotHorario[]> {
  const params = new URLSearchParams({
    proveedorId,
    servicioId,
    fecha
  });
  const response = await fetchConAuth(`${SOLICITUDES_URL}/slots-disponibles?${params.toString()}`, {
    headers: {
      Authorization: `Bearer ${token}`
    }
  });

  const payload: unknown = await response.json().catch(() => null);
  if (!response.ok) {
    const message = typeof payload === 'object' && payload !== null && 'message' in payload
      ? String(payload.message)
      : `Error al consultar horarios disponibles (${response.status})`;
    throw new Error(message);
  }

  return (payload as SlotHorario[]) || [];
}


function extraerMensaje(payload: unknown, porDefecto: string): string {
  if (typeof payload === 'object' && payload !== null) {
    if ('errors' in payload && payload.errors && typeof payload.errors === 'object') {
      const errorsObj = payload.errors as Record<string, string>;
      const detalles = Object.values(errorsObj).join('. ');
      if (detalles) {
        return detalles;
      }
    }
    if ('message' in payload && payload.message) {
      return String(payload.message);
    }
  }
  return porDefecto;
}

export async function obtenerMisSolicitudes(
  token: string,
  filtro: FiltroSolicitudes = {}
): Promise<PaginaResponse<SolicitudServicioResponse>> {
  const params = new URLSearchParams();
  if (filtro.estado) params.set('estado', filtro.estado);
  if (filtro.pagina !== undefined) params.set('pagina', String(filtro.pagina));
  if (filtro.tamano !== undefined) params.set('tamano', String(filtro.tamano));
  if (filtro.orden) params.set('orden', filtro.orden);
  if (filtro.direccion) params.set('direccion', filtro.direccion);
  const query = params.toString();

  const response = await fetchConAuth(query ? `${SOLICITUDES_URL}?${query}` : SOLICITUDES_URL, {
    headers: {
      Authorization: `Bearer ${token}`
    }
  });

  const payload: unknown = await response.json().catch(() => null);
  if (!response.ok) {
    throw new Error(extraerMensaje(payload, `Error al consultar solicitudes (${response.status})`));
  }

  return payload as PaginaResponse<SolicitudServicioResponse>;
}

export async function obtenerDetalleSolicitud(
  id: string,
  token: string
): Promise<SolicitudServicioResponse> {
  const response = await fetchConAuth(`${SOLICITUDES_URL}/${encodeURIComponent(id)}`, {
    headers: {
      Authorization: `Bearer ${token}`
    }
  });

  const payload: unknown = await response.json().catch(() => null);
  if (response.status === 403) {
    throw new Error('No tienes acceso a esta solicitud');
  }
  if (response.status === 404) {
    throw new Error('No se encontró la solicitud');
  }
  if (!response.ok) {
    throw new Error(extraerMensaje(payload, `Error al consultar la solicitud (${response.status})`));
  }

  return payload as SolicitudServicioResponse;
}

async function responderContrapropuesta(
  id: string,
  token: string,
  accion: 'aceptar' | 'rechazar',
  motivo?: string
): Promise<SolicitudServicioResponse> {
  const motivoNormalizado = motivo?.trim();
  const tieneMotivo = Boolean(motivoNormalizado && motivoNormalizado.length > 0);
  const response = await fetchConAuth(`${SOLICITUDES_URL}/${encodeURIComponent(id)}/contrapropuesta/${accion}`, {
    method: 'PATCH',
    headers: {
      Authorization: `Bearer ${token}`,
      ...(tieneMotivo ? { 'Content-Type': 'application/json' } : {})
    },
    ...(tieneMotivo ? { body: JSON.stringify({ motivo: motivoNormalizado }) } : {})
  });
  const payload: unknown = await response.json().catch(() => null);
  if (!response.ok) {
    throw new Error(extraerMensaje(payload, `No se pudo responder la contrapropuesta (${response.status})`));
  }
  return payload as SolicitudServicioResponse;
}

export function aceptarContrapropuesta(id: string, token: string): Promise<SolicitudServicioResponse> {
  return responderContrapropuesta(id, token, 'aceptar');
}

export function rechazarContrapropuesta(
  id: string,
  token: string,
  motivo?: string
): Promise<SolicitudServicioResponse> {
  return responderContrapropuesta(id, token, 'rechazar', motivo);
}

export async function cancelarSolicitud(
  id: string,
  request: CancelarSolicitudRequest,
  token: string
): Promise<SolicitudServicioResponse> {
  const response = await fetchConAuth(`${SOLICITUDES_URL}/${encodeURIComponent(id)}/cancelar`, {
    method: 'PATCH',
    headers: {
      'Content-Type': 'application/json',
      Authorization: `Bearer ${token}`
    },
    body: JSON.stringify({ motivo: request.motivo })
  });

  const payload: unknown = await response.json().catch(() => null);

  if (!response.ok) {
    let mensaje = `Error al cancelar la solicitud (${response.status})`;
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
