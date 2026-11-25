export const ZONA_HORARIA_CALI = 'America/Bogota';
export const HORIZONTE_MAXIMO_DIAS = 90;

const formatoFechaISOCali = new Intl.DateTimeFormat('en-CA', {
  timeZone: ZONA_HORARIA_CALI,
  year: 'numeric',
  month: '2-digit',
  day: '2-digit'
});

const formatoFechaHoraCali = new Intl.DateTimeFormat('es-CO', {
  dateStyle: 'medium',
  timeStyle: 'short',
  timeZone: ZONA_HORARIA_CALI
});

export function fechaActualCaliISO(): string {
  const partes = formatoFechaISOCali.formatToParts(new Date());
  const anio = partes.find((p) => p.type === 'year')?.value ?? '1970';
  const mes = partes.find((p) => p.type === 'month')?.value ?? '01';
  const dia = partes.find((p) => p.type === 'day')?.value ?? '01';
  return `${anio}-${mes}-${dia}`;
}

export function sumarDiasISO(fechaISO: string, dias: number): string {
  const partes = fechaISO.split('-').map(Number);
  if (partes.length !== 3 || partes.some((n) => Number.isNaN(n))) {
    return fechaISO;
  }
  const fechaUtc = new Date(Date.UTC(partes[0], partes[1] - 1, partes[2] + dias));
  const anio = fechaUtc.getUTCFullYear();
  const mes = String(fechaUtc.getUTCMonth() + 1).padStart(2, '0');
  const dia = String(fechaUtc.getUTCDate()).padStart(2, '0');
  return `${anio}-${mes}-${dia}`;
}

export function formatearFechaHoraCali(valor: string | null | undefined): string {
  if (!valor) {
    return '';
  }
  const limpio = valor.trim();
  const esLocalSinZona = /^\d{4}-\d{2}-\d{2}T\d{2}:\d{2}(?::\d{2}(?:\.\d+)?)?$/.test(limpio);
  const fecha = new Date(esLocalSinZona ? `${limpio}-05:00` : limpio);
  if (Number.isNaN(fecha.getTime())) {
    return valor;
  }
  return formatoFechaHoraCali.format(fecha);
}
