export const ZONA_HORARIA = 'America/Bogota';

export function fechaDesdeBackend(valor: string): Date {
    return new Date(/(?:Z|[+-]\d{2}:\d{2})$/.test(valor) ? valor : `${valor}-05:00`);
}

export function formatearFechaHora(valor: string | null | undefined): string {
    if (!valor) return '';
    const fecha = fechaDesdeBackend(valor);
    if (Number.isNaN(fecha.getTime())) return valor;
    return fecha.toLocaleString('es-CO', { dateStyle: 'medium', timeStyle: 'short', timeZone: ZONA_HORARIA });
}
