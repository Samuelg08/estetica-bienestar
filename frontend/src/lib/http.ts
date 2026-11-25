export const EVENTO_SESION_EXPIRADA = 'aura:sesion-expirada';
export const MENSAJE_SESION_EXPIRADA = 'Tu sesión expiró o fue cerrada. Inicia sesión nuevamente para continuar.';

export function notificarSesionExpirada(mensaje: string = MENSAJE_SESION_EXPIRADA): void {
    window.dispatchEvent(new CustomEvent<string>(EVENTO_SESION_EXPIRADA, { detail: mensaje }));
}

export async function fetchConAuth(input: RequestInfo | URL, init?: RequestInit): Promise<Response> {
    const respuesta = await fetch(input, init);
    if (respuesta.status === 401 && init?.headers && new Headers(init.headers).has('Authorization')) {
        notificarSesionExpirada();
    }
    return respuesta;
}
