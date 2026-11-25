import type { TipoMultimedia } from '../types/service';

export const EXTENSIONES_MULTIMEDIA: Record<TipoMultimedia, string[]> = {
    F: ['jpg', 'jpeg', 'png', 'webp'],
    V: ['mp4', 'webm', 'ogg', 'ogv', 'm4v', 'mov']
};

export const MAX_INSUMOS = 30;
export const MAX_MULTIMEDIA = 10;

export function esUrlHttpSegura(url: string): boolean {
    return /^https:\/\//i.test(url.trim());
}

export function esArchivoVideoDirecto(url: string): boolean {
    return /\.(mp4|webm|ogg|ogv|m4v|mov)(?:[?#].*)?$/i.test(url.trim());
}

export function extensionDeUrl(url: string): string | null {
    try {
        return new URL(url.trim()).pathname.split('.').pop()?.toLowerCase() ?? null;
    } catch {
        return null;
    }
}

export function claveUrl(url: string): string {
    try {
        const parsed = new URL(url.trim());
        return `${parsed.host.toLowerCase()}${parsed.pathname.replace(/\/+$/, '')}`;
    } catch {
        return url.trim().toLowerCase();
    }
}

export function claveNombre(valor: string): string {
    return valor.trim().replace(/\s+/g, ' ').normalize('NFD').replace(/\p{Diacritic}/gu, '').toLocaleLowerCase('es');
}
