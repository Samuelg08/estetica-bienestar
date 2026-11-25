export function mensajeDeErrorApi(payload: unknown, respaldo: string): string {
    if (typeof payload !== 'object' || payload === null) return respaldo;
    const datos = payload as Record<string, unknown>;
    const errores = datos.errors;
    if (typeof errores === 'object' && errores !== null) {
        const detalles = Object.values(errores as Record<string, unknown>)
            .filter((detalle): detalle is string => typeof detalle === 'string' && detalle.trim() !== '');
        if (detalles.length > 0) return detalles.join(' ');
    }
    for (const clave of ['mensaje', 'message']) {
        const valor = datos[clave];
        if (typeof valor === 'string' && valor.trim()) return valor.trim();
    }
    return respaldo;
}
